package com.github.tvbox.osc.ui.dialog;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.cast.dlna.dmc.DLNACastManager;
import com.android.cast.dlna.dmc.control.DeviceControl;
import com.android.cast.dlna.dmc.control.OnDeviceControlListener;
import com.android.cast.dlna.dmc.control.ServiceActionCallback;
import com.blankj.utilcode.util.ToastUtils;
import com.chad.library.adapter.base.BaseQuickAdapter;
import com.github.tvbox.osc.R;
import com.github.tvbox.osc.base.App;
import com.github.tvbox.osc.bean.CastVideo;
import com.github.tvbox.osc.ui.adapter.CastDevicesAdapter;
import com.lxj.xpopup.core.CenterPopupView;

import org.fourthline.cling.model.meta.Device;
import org.fourthline.cling.support.lastchange.EventedValue;
import org.fourthline.cling.support.model.TransportState;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

import kotlin.Unit;

/**
 * 手机端 DLNA 投屏设备列表。
 *
 * 原实现依赖的 DLNA-Cast V1.0.0 已从 JitPack 下架，现改用同作者 v2.0.0 的 dmc 模块：
 * v2 不再提供 ICast / cast(device, object) 便捷方法，改为 connectDevice 后显式发送
 * SetAVTransportURI，再发送 Play。这里同时补上失败提示，避免点了没反应。
 */
public class CastListDialog extends CenterPopupView {

    private final CastVideo castVideo;
    private CastDevicesAdapter adapter;
    private DeviceControl deviceControl;
    private Device<?, ?, ?> castingDevice;

    private final OnDeviceControlListener controlListener = new OnDeviceControlListener() {
        @Override
        public void onConnected(Device<?, ?, ?> device) {
        }

        @Override
        public void onDisconnected(Device<?, ?, ?> device) {
        }

        @Override
        public void onEventChanged(EventedValue<?> event) {
        }

        @Override
        public void onAvTransportStateChanged(TransportState state) {
        }

        @Override
        public void onRendererVolumeChanged(int volume) {
        }

        @Override
        public void onRendererVolumeMuteChanged(boolean mute) {
        }
    };

    public CastListDialog(@NonNull @NotNull Context context, CastVideo castVideo) {
        super(context);
        this.castVideo = castVideo;
    }

    @Override
    protected int getImplLayoutId() {
        return R.layout.dialog_cast;
    }

    @Override
    protected void onCreate() {
        super.onCreate();
        final DLNACastManager manager = DLNACastManager.INSTANCE;
        findViewById(R.id.btn_cancel).setOnClickListener(view -> dismiss());

        RecyclerView rv = findViewById(R.id.rv);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new CastDevicesAdapter();
        rv.setAdapter(adapter);

        findViewById(R.id.btn_confirm).setOnClickListener(view -> {
            adapter.setNewData(new ArrayList<>());
            // 只列出能接收投屏的 MediaRenderer，避免把路由器、NAS 等设备也显示出来。
            manager.search(manager.getDEVICE_TYPE_MEDIA_RENDERER());
        });

        manager.registerDeviceListener(adapter);
        manager.bindCastService(App.getInstance());

        adapter.setOnItemClickListener(new BaseQuickAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(BaseQuickAdapter baseAdapter, View view, int position) {
                Device<?, ?, ?> device = (Device<?, ?, ?>) baseAdapter.getItem(position);
                if (device != null) {
                    castTo(device);
                }
            }
        });
    }

    private void castTo(final Device<?, ?, ?> device) {
        final DLNACastManager manager = DLNACastManager.INSTANCE;
        if (castingDevice != null) {
            manager.disconnectDevice(castingDevice);
        }
        castingDevice = device;
        deviceControl = manager.connectDevice(device, controlListener);
        deviceControl.setAVTransportURI(castVideo.getUri(), castVideo.getName(), new ServiceActionCallback<Unit>() {
            @Override
            public void onSuccess(Unit result) {
                String name = device.getDetails() != null ? device.getDetails().getFriendlyName() : "电视";
                ToastUtils.showShort("正在投屏到：" + name);
                if (deviceControl != null) {
                    // 多数电视收到地址后会自动起播；对需要显式 Play 的设备再补一条指令。
                    deviceControl.play("1", new ServiceActionCallback<Unit>() {
                        @Override
                        public void onSuccess(Unit playResult) {
                        }

                        @Override
                        public void onFailure(String error) {
                            // 已开始播放的设备可能拒绝重复 Play，此时投屏本身已成功，不打扰用户。
                        }
                    });
                }
            }

            @Override
            public void onFailure(String error) {
                ToastUtils.showShort("投屏失败：" + error);
            }
        });
    }

    @Override
    protected void onDismiss() {
        super.onDismiss();
        DLNACastManager.INSTANCE.unregisterListener(adapter);
        if (castingDevice != null) {
            DLNACastManager.INSTANCE.disconnectDevice(castingDevice);
            castingDevice = null;
        }
        deviceControl = null;
        DLNACastManager.INSTANCE.unbindCastService(App.getInstance());
    }
}
