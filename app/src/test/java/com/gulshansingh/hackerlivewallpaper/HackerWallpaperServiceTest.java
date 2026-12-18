package com.gulshansingh.hackerlivewallpaper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.WallpaperInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.service.wallpaper.WallpaperService;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {24, 33, 35, 36, 37})
public class HackerWallpaperServiceTest {
    @Test
    public void systemCanDiscoverProtectedWallpaperAndSettings() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        PackageManager packages = context.getPackageManager();
        Intent wallpaper =
                new Intent(WallpaperService.SERVICE_INTERFACE).setPackage(context.getPackageName());
        ResolveInfo resolved = packages.resolveService(wallpaper, PackageManager.GET_META_DATA);
        assertNotNull(resolved);
        assertTrue(resolved.serviceInfo.exported);
        assertEquals(Manifest.permission.BIND_WALLPAPER, resolved.serviceInfo.permission);

        WallpaperInfo info = new WallpaperInfo(context, resolved);
        assertEquals(new ComponentName(context, HackerWallpaperService.class), info.getComponent());
        assertEquals(SettingsActivity.class.getName(), info.getSettingsActivity());
        assertTrue(
                packages.getActivityInfo(new ComponentName(context, SettingsActivity.class), 0)
                        .exported);
        assertNotNull(info.loadThumbnail(packages));
    }

    @Test
    public void serviceCanBindAndHideEngineBeforeSurfaceCreation() {
        var controller = Robolectric.buildService(HackerWallpaperService.class).create();
        try {
            HackerWallpaperService service = controller.get();
            assertNotNull(service.onBind(new Intent(WallpaperService.SERVICE_INTERFACE)));
            WallpaperService.Engine engine = service.onCreateEngine();
            engine.onCreate(engine.getSurfaceHolder());
            engine.onVisibilityChanged(false);
            engine.onDestroy();
        } finally {
            controller.destroy();
        }
    }
}
