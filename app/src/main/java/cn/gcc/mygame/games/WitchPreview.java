package cn.gcc.mygame.games;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.PolygonSpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.FloatArray;
import com.esotericsoftware.spine.AnimationState;
import com.esotericsoftware.spine.AnimationStateData;
import com.esotericsoftware.spine.Skeleton;
import com.esotericsoftware.spine.SkeletonBinary;
import com.esotericsoftware.spine.SkeletonData;
import com.esotericsoftware.spine.SkeletonRenderer;

/** All texture, skeleton and animation state operations run on the GL thread. */
public class WitchPreview extends ApplicationAdapter {
    public interface Listener {
        void onAnimation(String name);
        void onError();
    }

    private final Listener listener;
    private final OrthographicCamera camera = new OrthographicCamera();
    private TextureAtlas atlas;
    private PolygonSpriteBatch batch;
    private SkeletonRenderer renderer;
    private Skeleton skeleton;
    private AnimationState state;
    private int animationIndex = -1;
    private boolean ready;
    private float contentWidth = 1, contentHeight = 1, centerX, centerY;

    public WitchPreview(Listener listener) {
        this.listener = listener;
    }

    @Override
    public void create() {
        try {
            atlas = new TextureAtlas(Gdx.files.internal("nvwu.atlas"));
            SkeletonData data = new SkeletonBinary(atlas)
                    .readSkeletonData(Gdx.files.internal("nvwu.skel"));
            skeleton = new Skeleton(data);
            state = new AnimationState(new AnimationStateData(data));
            renderer = new SkeletonRenderer();
            // Source PNG edge pixels are premultiplied; keep the renderer blend mode in sync.
            renderer.setPremultipliedAlpha(true);
            batch = new PolygonSpriteBatch();
            ready = true;
            nextAnimation();
            if (data.getAnimations().size == 0) {
                listener.onError();
            }
        } catch (RuntimeException error) {
            ready = false;
            Gdx.app.error("WitchPreview", "Unable to load Spine assets", error);
            listener.onError();
        }
    }

    public void nextAnimation() {
        if (!ready || skeleton.getData().getAnimations().size == 0) return;
        animationIndex = (animationIndex + 1) % skeleton.getData().getAnimations().size;
        String name = skeleton.getData().getAnimations().get(animationIndex).getName();
        skeleton.setToSetupPose();
        state.setAnimation(0, name, true);
        state.apply(skeleton);
        skeleton.updateWorldTransform();
        Vector2 offset = new Vector2();
        Vector2 size = new Vector2();
        skeleton.getBounds(offset, size, new FloatArray());
        contentWidth = Math.max(size.x, 1);
        contentHeight = Math.max(size.y, 1);
        centerX = offset.x + size.x / 2;
        centerY = offset.y + size.y / 2;
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        listener.onAnimation(name);
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        float aspect = (float) width / height;
        float worldHeight = Math.max(contentHeight, contentWidth / aspect) * 1.3f;
        camera.setToOrtho(false, worldHeight * aspect, worldHeight);
        camera.position.set(centerX, centerY, 0);
        camera.update();
    }

    @Override
    public void render() {
        Gdx.gl.glClearColor(0.16f, 0.18f, 0.22f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if (!ready) return;
        float delta = Math.min(Gdx.graphics.getDeltaTime(), 0.1f);
        skeleton.update(delta);
        state.update(delta);
        state.apply(skeleton);
        skeleton.updateWorldTransform();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        renderer.draw(batch, skeleton);
        batch.end();
    }

    @Override
    public void dispose() {
        ready = false;
        if (batch != null) batch.dispose();
        if (atlas != null) atlas.dispose();
    }
}
