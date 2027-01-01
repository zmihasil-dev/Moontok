/*
   Copyright 2025 Kyant

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
 */

package cat.narezany.margyt;

// Android Views adaptation of Kyant Backdrop Shaders.kt. See third_party/kyant-backdrop.
final class KyantLens {
    private KyantLens(){}
    static final String OPTICS = """
float2 safeNormal(float2 v){return v/max(length(v),0.0001);}

float radiusAt(float2 centeredCoord, float4 radii) {
    if (centeredCoord.x >= 0.0) {
        if (centeredCoord.y <= 0.0) return radii.y;
        else return radii.z;
    } else {
        if (centeredCoord.y <= 0.0) return radii.x;
        else return radii.w;
    }
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    if (cornerCoord.x >= 0.0 || cornerCoord.y >= 0.0) {
        return sign(coord) * safeNormal(max(cornerCoord, 0.0));
    } else {
        float gradX = step(cornerCoord.y, cornerCoord.x);
        return sign(coord) * float2(gradX, 1.0 - gradX);
    }
}
float circleMap(float x) {return 1.0-sqrt(max(0.0,1.0-x*x));}
// QWEA0 GlassLensRenderer: smooth square bevel, combined with Kyant circleMap.
float glassSlope(float x){return mix(circleMap(x),x*x,0.62);}
float2 kyantNormal(float2 p,float2 halfSize,float radius) {
    float gradRadius=min(radius*1.5,min(halfSize.x,halfSize.y));
    return safeNormal(gradSdRoundedRect(p,halfSize,gradRadius)+0.48*safeNormal(p));
}
""";
    static final String TOUCH=OPTICS+"""
uniform shader content;
uniform float2 center;
uniform float2 halfSize;
uniform float2 limit;
uniform float strength;
half4 main(float2 p){
    float2 q=p-center;
    float r=min(halfSize.x,halfSize.y);
    float d=sdRoundedRect(q,halfSize,r);
    if(d>=0.0)return content.eval(p);
    float edge=circleMap(clamp(1.0+d/r,0.0,1.0));
    float fade=smoothstep(0.0,0.14,-d/r);
    float2 delta=kyantNormal(q,halfSize,r)*edge*r*0.68+q*0.14;
    return content.eval(clamp(p-delta*strength*fade,float2(0.5),limit));
}
""";
}
