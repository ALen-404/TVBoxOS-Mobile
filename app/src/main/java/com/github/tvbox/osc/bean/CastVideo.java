package com.github.tvbox.osc.bean;

import androidx.annotation.NonNull;

/**
 * 投屏媒体信息。DLNA-Cast v2 不再要求实现 ICast，改由调用方直接传标题与地址。
 */
public class CastVideo {

    private final String name;
    private final String url;

    public CastVideo(String name, String url) {
        this.name = name;
        this.url = url;
    }

    @NonNull
    public String getUri() {
        return url;
    }

    @NonNull
    public String getName() {
        return name;
    }
}
