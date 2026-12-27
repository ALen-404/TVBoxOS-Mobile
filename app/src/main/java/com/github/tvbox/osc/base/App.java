package com.github.tvbox.osc.base;

import android.text.TextUtils;

import androidx.multidex.MultiDexApplication;

import com.github.catvod.crawler.JsLoader;
import com.github.tvbox.osc.R;
import com.github.tvbox.osc.bean.Subscription;
import com.github.tvbox.osc.bean.VodInfo;
import com.github.tvbox.osc.callback.EmptyCallback;
import com.github.tvbox.osc.callback.LoadingCallback;
import com.github.tvbox.osc.data.AppDataManager;
import com.github.tvbox.osc.server.ControlManager;
import com.github.tvbox.osc.ui.activity.MainActivity;
import com.github.tvbox.osc.util.EpgUtil;
import com.github.tvbox.osc.util.FileUtils;
import com.github.tvbox.osc.util.HawkConfig;
import com.github.tvbox.osc.util.LOG;
import com.github.tvbox.osc.util.OkGoHelper;
import com.github.tvbox.osc.util.PlayerHelper;
import com.github.tvbox.osc.util.Utils;
import com.kingja.loadsir.core.LoadSir;
import com.orhanobut.hawk.Hawk;
import com.p2p.P2PClass;
import com.whl.quickjs.android.QuickJSLoader;

import java.util.ArrayList;
import java.util.List;

import cat.ereza.customactivityoncrash.config.CaocConfig;
import me.jessyan.autosize.AutoSizeConfig;
import me.jessyan.autosize.unit.Subunits;

/**
 * @author pj567
 * @date :2020/12/17
 * @description:
 */
public class App extends MultiDexApplication {
    // rev 2：移出已无法正常更新的 tv.alenliao.fun，并把受影响的旧安装切换到可用的内置源。
    private static final int BUILTIN_SUBSCRIPTION_REV = 2;
    private static final String RETIRED_BUILTIN_API = "https://tv.alenliao.fun/";
    private static App instance;

    private static P2PClass p;
    public static String burl;

    public boolean isNormalStart;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        initParams();
        // OKGo
        OkGoHelper.init(); //台标获取
        EpgUtil.init();
        // 初始化Web服务器
        ControlManager.init(this);
        //初始化数据库
        AppDataManager.init();
        LoadSir.beginBuilder()
                .addCallback(new EmptyCallback())
                .addCallback(new LoadingCallback())
                .commit();
        AutoSizeConfig.getInstance()
                .setExcludeFontScale(true)
                .setCustomFragment(true)
                .getUnitsManager()
                .setSupportDP(false)
                .setSupportSP(false)
                .setSupportSubunits(Subunits.MM);
        PlayerHelper.init();
        QuickJSLoader.init();
        FileUtils.cleanPlayerCache();
        initCrashConfig();
        Utils.initTheme();
    }

    private void initParams() {
        // Hawk
        Hawk.init(this).build();
        Hawk.put(HawkConfig.DEBUG_OPEN, false);

        putDefault(HawkConfig.HOME_REC, 0);                  //推荐: 0=豆瓣热播, 1=站点推荐
        putDefault(HawkConfig.PLAY_TYPE, 2);                 //播放器: 0=系统, 1=IJK, 2=Exo
        putDefault(HawkConfig.IJK_CODEC, "硬解码");           //IJK解码: 软解码, 硬解码
        putDefault(HawkConfig.BACKGROUND_PLAY_TYPE,2);           //后台播放: 0 关闭,1 开启,2 画中画
        putDefault(HawkConfig.DOH_URL, 0);                   //安全DNS: 0=关闭, 1=腾讯, 2=阿里, 3=360, 4=Google, 5=AdGuard, 6=Quad9
        putDefault(HawkConfig.PLAY_SCALE, 0);                //画面缩放: 0=默认, 1=16:9, 2=4:3, 3=填充, 4=原始, 5=裁剪
        putDefault(HawkConfig.HISTORY_NUM, 2);                //历史记录数量: 0=30, 1=50, 2=70
        putDefaultApi();
    }

    private void putDefaultApi() {
        String[] apis = getResources().getStringArray(R.array.api);
        String[] apiNames = getResources().getStringArray(R.array.api_names);
        int installedRev = Hawk.get(HawkConfig.BUILTIN_SUBSCRIPTION_REV, 0);
        if (apis.length == 0 || installedRev >= BUILTIN_SUBSCRIPTION_REV) {
            return;
        }

        List<Subscription> subscriptions = Hawk.get(HawkConfig.SUBSCRIPTIONS, new ArrayList<Subscription>());
        if (subscriptions == null) {
            subscriptions = new ArrayList<>();
        }
        String currentApi = Hawk.get(HawkConfig.API_URL, "");
        if (currentApi == null) {
            currentApi = "";
        }
        currentApi = currentApi.trim();

        // rev 1 的旧安装曾自动写入 tv.alenliao.fun；升级到 rev 2 时移除该项，不碰用户后来手动添加或选中的其他订阅。
        if (installedRev >= 1 && installedRev < 2) {
            boolean removedSelected = false;
            for (int i = subscriptions.size() - 1; i >= 0; i--) {
                Subscription item = subscriptions.get(i);
                if (item == null) {
                    continue;
                }
                String url = item.getUrl() == null ? "" : item.getUrl().trim();
                if (RETIRED_BUILTIN_API.equals(url)) {
                    if (item.isChecked()) {
                        removedSelected = true;
                    }
                    subscriptions.remove(i);
                }
            }
            if (removedSelected || RETIRED_BUILTIN_API.equals(currentApi)) {
                currentApi = "";
            }
        }

        boolean hasSelected = false;
        String checkedUrl = "";
        for (Subscription item : subscriptions) {
            if (item != null && item.isChecked()) {
                hasSelected = true;
                checkedUrl = item.getUrl() == null ? "" : item.getUrl().trim();
                break;
            }
        }
        if (hasSelected && TextUtils.isEmpty(currentApi)) {
            currentApi = checkedUrl;
        }
        // 旧安装里已经存在可用内置项时，新补入的内置项不能抢走默认选中；先让原有内置项保持优先。
        boolean hasExistingBuiltin = false;
        for (Subscription item : subscriptions) {
            if (item == null) {
                continue;
            }
            String itemUrl = item.getUrl() == null ? "" : item.getUrl().trim();
            for (String api : apis) {
                if (api != null && itemUrl.equals(api.trim())) {
                    hasExistingBuiltin = true;
                    break;
                }
            }
            if (hasExistingBuiltin) {
                break;
            }
        }

        // 按 URL 去重后补充内置项。老用户升级时保留已有订阅和当前选中项；全新安装默认选中第一个内置源。
        for (int i = 0; i < apis.length; i++) {
            String url = apis[i] == null ? "" : apis[i].trim();
            if (TextUtils.isEmpty(url)) {
                continue;
            }
            boolean exists = false;
            for (Subscription item : subscriptions) {
                if (item != null && url.equals(item.getUrl() == null ? "" : item.getUrl().trim())) {
                    exists = true;
                    break;
                }
            }
            if (exists) {
                continue;
            }
            String name = i < apiNames.length && !TextUtils.isEmpty(apiNames[i]) ? apiNames[i].trim() : "订阅: " + (i + 1);
            boolean select = !hasSelected && !hasExistingBuiltin && TextUtils.isEmpty(currentApi);
            subscriptions.add(new Subscription(name, url).setChecked(select));
            if (select) {
                currentApi = url;
                hasSelected = true;
                hasExistingBuiltin = true;
            }
        }

        // 被移除的源恰好是当前源时，优先切到仍然存在的第一个内置源（正常即「绿色直连源」）。
        if (!hasSelected && TextUtils.isEmpty(currentApi)) {
            for (String api : apis) {
                String url = api == null ? "" : api.trim();
                if (TextUtils.isEmpty(url)) {
                    continue;
                }
                for (Subscription item : subscriptions) {
                    if (item != null && url.equals(item.getUrl() == null ? "" : item.getUrl().trim())) {
                        item.setChecked(true);
                        currentApi = url;
                        break;
                    }
                }
                if (!TextUtils.isEmpty(currentApi)) {
                    break;
                }
            }
            if (TextUtils.isEmpty(currentApi)) {
                for (Subscription item : subscriptions) {
                    if (item != null && !TextUtils.isEmpty(item.getUrl())) {
                        item.setChecked(true);
                        currentApi = item.getUrl().trim();
                        break;
                    }
                }
            }
        }
        Hawk.put(HawkConfig.SUBSCRIPTIONS, subscriptions);
        Hawk.put(HawkConfig.API_URL, currentApi);
        Hawk.put(HawkConfig.BUILTIN_SUBSCRIPTION_REV, BUILTIN_SUBSCRIPTION_REV);
    }

    public static App getInstance() {
        return instance;
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        JsLoader.load();
    }

    private void putDefault(String key, Object value) {
        if (!Hawk.contains(key)) {
            Hawk.put(key, value);
        }
    }


    private VodInfo vodInfo;
    public void setVodInfo(VodInfo vodinfo){
        this.vodInfo = vodinfo;
    }
    public VodInfo getVodInfo(){
        return this.vodInfo;
    }

    public static P2PClass getp2p() {
        try {
            if (p == null) {
                p = new P2PClass(instance.getExternalCacheDir().getAbsolutePath());
            }
            return p;
        } catch (Exception e) {
            LOG.e(e.toString());
            return null;
        }
    }

    private void initCrashConfig(){
        //配置全局异常崩溃操作
        CaocConfig.Builder.create()
                .backgroundMode(CaocConfig.BACKGROUND_MODE_SILENT) //背景模式,开启沉浸式
                .enabled(true) //是否启动全局异常捕获
                .showErrorDetails(true) //是否显示错误详细信息
                .showRestartButton(true) //是否显示重启按钮
                .trackActivities(true) //是否跟踪Activity
                .minTimeBetweenCrashesMs(2000) //崩溃的间隔时间(毫秒)
                .errorDrawable(R.drawable.app_icon) //错误图标
                .restartActivity(MainActivity.class) //重新启动后的activity
                .apply();
    }

}
