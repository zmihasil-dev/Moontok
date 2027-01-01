// MargyT, narezany, 1bf0114 (GPL-3.0). https://git.narez.xyz/narezany/MargyT
package com.ss.android.ugc.aweme.models;

public class MessageBubbleStyle {
    public final MessageBubbleStyleData data = null;
    public final String label = null;
    public final String resourceId = null;
    public String title;
    public String urlPrefix;

    public MessageBubbleStyle(String title, String resourceId, String urlPrefix, MessageBubbleStyleData data, String label, long loadTime) { }

    public static class MessageBubbleStyleData {
        public final String bubbleImageKey = null, thumbnailImageKey = null;
        public final Long endDate = null, startDate = null;
        public final boolean isLockedWheeBubble = false;

        public MessageBubbleStyleData(String image, String small, String thumbnail, ImageSize size, StretchPosition stretch, boolean tile, boolean still,
                                      MessageBubbleInsetsData insets, String colour, Long start, Long end, String back, String backDark, boolean locked) { }

        public static class ImageSize { public ImageSize(float width, float height) { } }

        public static class StretchPosition { public StretchPosition(float x0, float x1, float y0, float y1) { } }

        public static class MessageBubbleInsetsData { public MessageBubbleInsetsData(float top, float left, float bottom, float right) { } }
    }
}
