package cn.gcc.mygame.games;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData;
import com.esotericsoftware.spine.*;
import com.esotericsoftware.spine.attachments.*;
import org.junit.Test;
import java.io.File;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

/** Parses the shipped binary without a GL context and checks atlas references. */
public class SpineAssetsTest {
    @Test
    public void shippedSkeletonAndAnimationsMatchRuntimeAndAtlas() {
        File assets = new File("src/main/assets");
        if (!assets.isDirectory()) assets = new File("app/src/main/assets");
        FileHandle directory = new FileHandle(assets);
        TextureAtlasData atlas = new TextureAtlasData(directory.child("nvwu.atlas"), directory, false);
        Set<String> regions = new HashSet<>();
        for (TextureAtlasData.Region region : atlas.getRegions()) regions.add(region.name);
        for (TextureAtlasData.Page page : atlas.getPages()) assertTrue(page.textureFile.exists());
        AttachmentLoader loader = new AttachmentLoader() {
            public RegionAttachment newRegionAttachment(Skin skin, String name, String path) {
                assertTrue("Missing region: " + path, regions.contains(path));
                return new RegionAttachment(name);
            }
            public MeshAttachment newMeshAttachment(Skin skin, String name, String path) {
                assertTrue("Missing mesh: " + path, regions.contains(path));
                return new MeshAttachment(name);
            }
            public BoundingBoxAttachment newBoundingBoxAttachment(Skin skin, String name) {
                return new BoundingBoxAttachment(name);
            }
            public ClippingAttachment newClippingAttachment(Skin skin, String name) {
                return new ClippingAttachment(name);
            }
            public PathAttachment newPathAttachment(Skin skin, String name) {
                return new PathAttachment(name);
            }
            public PointAttachment newPointAttachment(Skin skin, String name) {
                return new PointAttachment(name);
            }
        };
        SkeletonData data = new SkeletonBinary(loader).readSkeletonData(directory.child("nvwu.skel"));
        assertTrue(data.getBones().size > 0);
        assertTrue(data.getAnimations().size > 0);
        for (Animation animation : data.getAnimations()) {
            System.out.println("Spine animation: " + animation.getName());
            Skeleton skeleton = new Skeleton(data);
            AnimationState state = new AnimationState(new AnimationStateData(data));
            state.setAnimation(0, animation.getName(), true);
            for (int i = 0; i < 120; i++) {
                state.update(animation.getDuration() / 60f);
                state.apply(skeleton);
                skeleton.updateWorldTransform();
            }
        }
    }
}
