package ru.k1teeer.tennis;

import android.animation.ValueAnimator;
import android.os.Build;
import android.os.Bundle;
import android.view.DisplayCutout;
import android.view.WindowManager;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

public class AndroidLauncher extends AndroidApplication {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        AndroidApplicationConfiguration configuration = new AndroidApplicationConfiguration();
        configuration.useImmersiveMode = true;
        configuration.disableAudio = false;
        boolean reduceMotion = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled();
        TennisGame game = new TennisGame(reduceMotion);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams window = getWindow().getAttributes();
            window.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(window);
            getWindow().getDecorView().setOnApplyWindowInsetsListener((view, insets) -> {
                DisplayCutout cutout = insets.getDisplayCutout();
                game.setTopInset(cutout == null ? 0 : cutout.getSafeInsetTop());
                return view.onApplyWindowInsets(insets);
            });
        }
        initialize(game, configuration);
    }
}
