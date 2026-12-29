package cat.narezany.margyt;

import android.graphics.RenderNode;
import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;

final class TabLens {
    private static final String LENS="""
        uniform shader content;
        uniform float4 shape;
        uniform float4 motion;
        uniform float2 sampleHi;
        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + r;
            return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
        }

        float lensSDF(float2 p) {
            float2 q = p-shape.xy;
            float u = clamp(q.x / shape.z, -1.0, 1.0);
            q.y *= 1.0-motion.y*u*0.14;
            q.x += motion.y*shape.w*0.10*(q.y*q.y/(shape.w*shape.w)-0.25);
            return sdRoundedBox(q,shape.zw,shape.w*0.98);
        }
        half4 main(float2 coord) {
            half4 base = content.eval(coord);
            float2 p = coord;
            float press = motion.x;
            float unit = motion.z;
            float2 pos = p-shape.xy;
            if(abs(pos.x)>shape.z+3.0*unit || abs(pos.y)>shape.w+3.0*unit)return base;
            float d = lensSDF(p);
            float cov = clamp(0.5-d/1.5,0.0,1.0);
            if(cov<=0.004) {
                float shade = (1.0-smoothstep(0.0,3.0*unit,d))*0.14*press;
                return half4(base.rgb*(1.0-shade), base.a+(1.0-base.a)*shade);
            }
            float bevel = shape.w*0.43;
            float falloff = 0.65;
            float refractPx = shape.w*0.32;
            float refractDir = -1.0;
            float dispersion = 0.057;
            float2 sampleLo = float2(0.5);
            float2 lightDir = normalize(float2(-0.74+motion.y*0.45,-0.83));
            float specStrength = 1.65;
            float rimBandMax = max(2.0,4.0*unit);
            float2 n = float2(
            lensSDF(p + float2(1.0, 0.0)) - lensSDF(p - float2(1.0, 0.0)),
            lensSDF(p + float2(0.0, 1.0)) - lensSDF(p - float2(0.0, 1.0))
            );
            float nLen = length(n);
            if (nLen > 0.0001) {
                n = n / nLen;
            } else {
                n = float2(0.0, -1.0);
            }
            float t = clamp(-d / max(bevel, 1.0), 0.0, 1.0);
            float edge = 1.0 - t;
            float slope;
            if (falloff > 0.001) {
                float gB = pow(5.0, -falloff);
                slope = (pow(1.0 + 4.0 * t, -falloff) - gB) / (1.0 - gB);
            } else {
                slope = edge * edge;
            }
            float refr = refractPx * (1.0 + 0.6 * press);
            float2 offset = n * (refractDir * slope * refr);

            offset.y *= 0.19+0.49*abs(n.x);
            offset.x += motion.y*unit*1.7*pow(max(0.0,1.0-t),2.0);
            float2 cR = coord + offset * (1.0 - dispersion * slope);
            float2 cG = coord + offset;
            float2 cB = coord + offset * (1.0 + dispersion * slope);
            float2 lo = sampleLo;
            float2 hi = sampleHi;
            cR = clamp(cR, lo, hi);
            cG = clamp(cG, lo, hi);
            cB = clamp(cB, lo, hi);

            half4 mid = content.eval(cG);
            float alpha = float(mid.a);
            float3 col = float3(content.eval(cR).r, mid.g, content.eval(cB).b);
            col = clamp(col, float3(0.0),float3(alpha));
            float facing = dot(n, -lightDir);
            float lobeF = pow(max(facing, 0.0), 4.5);
            float lobeB = pow(max(-facing, 0.0), 4.5);
            float bandW = clamp(bevel * 0.3, 2.0, rimBandMax);
            float glowIn = clamp((-d - 1.0) / 2.0, 0.0, 1.0);
            float glow = glowIn * pow(clamp(1.0 - (-d - 3.0) / bandW, 0.0, 1.0), 1.5) * cov;
            float hair = clamp(1.0 - abs(d + 1.0) / 2.0, 0.0, 1.0) * cov;
            float spec = (hair * 0.70 * (lobeF + lobeB) + glow * 0.10 * lobeF)
            * specStrength * (1.0 - 0.35 * press);

            float edgeLight = spec+0.17*hair+0.09*glow;
            float body = 0.13*(1.0-alpha);
            col += mix(float3(0.66,0.72,0.86),float3(0.93,0.95,1.0),motion.w)*body;
            alpha += body;
            float inner = exp(-abs(d)/max(1.0,unit*2.7));
            float gleam = clamp(edgeLight + (0.05+0.09*inner)*(1.0-motion.w),0.0,0.94);
            col = col*(1.0-inner*0.20) + (float3(1.0)-col)*gleam;
            alpha = alpha+(1.0-alpha)*gleam;
            return mix(base, half4(half3(col),half(alpha)),half(cov*press));
        }
        """;
    private final RuntimeShader shader=new RuntimeShader(LENS);
    private float oldX,oldY,oldWidth,oldHeight,oldAmount,oldVelocity;
    private boolean oldLight;
    private int oldW,oldH;

    void apply(RenderNode node,float x,float y,float width,float height,float amount,float velocity,float unit,boolean light){
        int w=node.getWidth(),h=node.getHeight();
        if(x==oldX&&y==oldY&&width==oldWidth&&height==oldHeight&&amount==oldAmount&&velocity==oldVelocity&&oldLight==light&&w==oldW&&h==oldH)return;
        shader.setFloatUniform("shape",x,y,width,height);
        shader.setFloatUniform("motion",amount,velocity,unit,light?1f:0f);
        shader.setFloatUniform("sampleHi",w-.5f,h-.5f);
        node.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader,"content"));
        oldX=x;oldY=y;oldWidth=width;oldHeight=height;
        oldAmount=amount;oldVelocity=velocity;oldLight=light;oldW=w;oldH=h;
    }
}
