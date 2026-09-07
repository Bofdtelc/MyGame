package cn.gcc.mygame.games;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

import cn.gcc.mygame.R;

/** Hosts the GL view separately from the Canvas-based tower defence game. */
public class SpinePreviewActivity extends AndroidApplication {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView animationLabel = new TextView(this);
        animationLabel.setText(R.string.spine_loading);
        animationLabel.setPadding(16, 0, 16, 0);
        WitchPreview preview = new WitchPreview(new WitchPreview.Listener() {
            @Override
            public void onAnimation(String name) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        animationLabel.setText(getString(R.string.spine_current_animation, name));
                    }
                });
            }

            @Override
            public void onError() {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        new AlertDialog.Builder(SpinePreviewActivity.this)
                                .setMessage(R.string.spine_load_error)
                                .setPositiveButton(R.string.action_back, (dialog, which) -> finish())
                                .setOnCancelListener(dialog -> finish())
                                .show();
                    }
                });
            }
        });
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useAccelerometer = false;
        config.useCompass = false;
        config.disableAudio = true;
        View glView = initializeForView(preview, config);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(android.view.Gravity.CENTER_VERTICAL);
        Button back = new Button(this);
        back.setText(R.string.action_back);
        back.setOnClickListener(v -> finish());
        Button next = new Button(this);
        next.setText(R.string.spine_next_animation);
        next.setOnClickListener(v -> Gdx.app.postRunnable(preview::nextAnimation));
        controls.addView(back);
        controls.addView(animationLabel, new LinearLayout.LayoutParams(0, -2, 1));
        controls.addView(next);
        root.addView(controls, new LinearLayout.LayoutParams(-1, -2));
        root.addView(glView, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }
}
