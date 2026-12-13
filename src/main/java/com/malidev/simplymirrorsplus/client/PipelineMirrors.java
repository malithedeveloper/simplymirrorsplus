//? if >=26.2 {
/*package com.malidev.simplymirrorsplus.client;

import com.malidev.simplymirrorsplus.SimplyMirrorsPlus;
import com.malidev.simplymirrorsplus.math.MirrorFaceSet;
import com.malidev.simplymirrorsplus.math.MirrorFrameMesh;
import com.malidev.simplymirrorsplus.math.MirrorGeometry;
import com.malidev.simplymirrorsplus.math.MirrorMatrices;
import com.malidev.simplymirrorsplus.math.MirrorPatch;
import com.malidev.simplymirrorsplus.math.MirrorSurface;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
//? if >=26.4 {
/^import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.UniformType;
import net.minecraft.client.renderer.RenderPassLayouts;
^///?} else if >=26.3 {
/^import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.vertex.VertexFormat;
^///?} else {
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.vertex.VertexFormat;
//?}
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.ResourceLocation;

/^*
 * Draws the mirrors through the game's own render API, for the graphics backends other than OpenGL that
 * Minecraft has offered since 26.2. It does what the OpenGL classes of the core do, with the same shaders
 * written for the game's shader loader. Clip positions are worked out on the CPU, as there, so one small vertex
 * shader serves the surfaces, the frames and the settings screen.
 ^/
final class PipelineMirrors {
    private static final String LABEL="Simply Mirrors Plus";
    private static final VertexFormat FORMAT=VertexFormat.builder(0).addAttribute("Clip",GpuFormat.RGBA32_FLOAT).addAttribute("Data",GpuFormat.RGB32_FLOAT).build();
    private static final int FLOATS=7;
    private static final VertexFormat BACKDROP_FORMAT=VertexFormat.builder(0).addAttribute("Position",GpuFormat.RGB32_FLOAT)
        .addAttribute("Tile",GpuFormat.RG32_FLOAT).addAttribute("Place",GpuFormat.RG32_FLOAT).addAttribute("Fit",GpuFormat.RG32_FLOAT).build();
    private static final int BACKDROP_FLOATS=9;
    private static final BindGroupLayout BACKDROP_UNIFORMS=BindGroupLayout.builder().withUniform("MirrorBackdrop",UniformType.UNIFORM_BUFFER).build();
    // Depth is reversed from 26.2 on: near is 1. A mirror and its frame show only where nothing stands in front of them.
    private static final RenderPipeline COMPOSITE=pipeline("mirror_composite","mirror","mirror_composite",FORMAT,null,CompareOp.GREATER_THAN_OR_EQUAL,ColorTargetState.DEFAULT);
    private static final RenderPipeline FRAME=pipeline("mirror_frame","mirror","mirror_frame",FORMAT,null,CompareOp.GREATER_THAN_OR_EQUAL,ColorTargetState.DEFAULT);
    private static final RenderPipeline BACKDROP=pipeline("mirror_backdrop","mirror_backdrop","mirror_backdrop",BACKDROP_FORMAT,BACKDROP_UNIFORMS,CompareOp.GREATER_THAN_OR_EQUAL,ColorTargetState.DEFAULT);
    private static final RenderPipeline PREVIEW=pipeline("mirror_preview","mirror","mirror_screen",FORMAT,null,CompareOp.ALWAYS_PASS,ColorTargetState.DEFAULT);
    // The screen image is premultiplied.
    private static final RenderPipeline SCREEN=pipeline("mirror_screen","mirror","mirror_screen",FORMAT,null,CompareOp.ALWAYS_PASS,
        new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA));
    private static final int[] TRIANGLES={0,1,2,0,2,3};
    /^* Reversed depth runs from 1 at the camera to 0 at the far plane; this is as far as it can go without depth clamping. ^/
    private static final float FAR=1e-6f;

    /^* Merged rectangles of large mirrors by plane, built again only when the plane's faces change. ^/
    private final Map<String,Object[]> merged=new LinkedHashMap<String,Object[]>(16,.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,Object[]> eldest) { return size()>64; }
    };
    private final Map<String,MirrorFrameMesh> frameMeshes=new HashMap<String,MirrorFrameMesh>();
    /^* Backdrop pictures by {@link GlMirrorBackdrop#pictureKey}; null where the picture cannot be read. ^/
    private final Map<String,Picture> pictures=new HashMap<String,Picture>();
    private final double[] corners=new double[12];
    private final float[] corner=new float[4*BACKDROP_FLOATS];
    private ByteBuffer vertices=ByteBuffer.allocateDirect(4096).order(ByteOrder.nativeOrder());
    private final ByteBuffer uniforms=ByteBuffer.allocateDirect(208).order(ByteOrder.nativeOrder());
    private int frameVertices;
    private Picture screen;

    private static final class Picture {
        final GpuTexture texture;
        final GpuTextureView view;
        final int width,height;
        Picture(GpuTexture texture,int width,int height) {
            this.texture=texture;this.width=width;this.height=height;
            view=RenderSystem.getDevice().createTextureView(texture);
        }
        void close() { view.close();texture.close(); }
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(SimplyMirrorsPlus.MOD_ID,path); }

    private static RenderPipeline pipeline(String name,String vertex,String fragment,VertexFormat format,BindGroupLayout uniforms,CompareOp depth,ColorTargetState color) {
        RenderPipeline.Builder builder=RenderPipeline.builder()
            .withLocation(id("pipeline/"+name))
            .withVertexShader(id("core/"+vertex))
            .withFragmentShader(id("core/"+fragment))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexBinding(0,format)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(depth,false))
            .withColorTargetState(color);
        if(uniforms!=null)builder.withBindGroupLayout(uniforms);
        return builder.build();
    }

    /^* Draws {@code faces} into {@code target}, each pixel showing the part of {@code source} that lies behind it. ^/
    void composite(RenderTarget target,GpuTextureView source,float[] viewProjection,double[] eye,float[] capture,double[] captureEye,List<MirrorSurface> faces) {
        if(faces.isEmpty())return;
        List<? extends MirrorGeometry> geometry=geometry(faces);
        ByteBuffer out=reserve(geometry.size()*6*FLOATS);
        for(MirrorGeometry surface:geometry) {
            surface.writeCorners(corners);
            for(int index:TRIANGLES) {
                int at=index*3;
                clip(out,viewProjection,corners[at]-eye[0],corners[at+1]-eye[1],corners[at+2]-eye[2],.00001);
                float sx=(float)(corners[at]-captureEye[0]),sy=(float)(corners[at+1]-captureEye[1]),sz=(float)(corners[at+2]-captureEye[2]);
                out.putFloat(capture[0]*sx+capture[4]*sy+capture[8]*sz+capture[12]);
                out.putFloat(capture[1]*sx+capture[5]*sy+capture[9]*sz+capture[13]);
                out.putFloat(capture[3]*sx+capture[7]*sy+capture[11]*sz+capture[15]);
            }
        }
        draw(target,COMPOSITE,source,RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),null,geometry.size()*6);
    }

    /^* Adds the frame around {@code surfaces} to the frames drawn by the next {@link #drawFrames}. ^/
    void frame(float[] sprite,float light,float[] viewProjection,double[] eye,List<MirrorSurface> surfaces) {
        MirrorFrameMesh mesh=frameMesh(surfaces);
        if(mesh.count==0)return;
        if(frameVertices==0)vertices.clear();
        ByteBuffer out=grow(mesh.count*6*FLOATS);
        float[] q=mesh.quads;
        for(int quad=0;quad<mesh.count;quad++) {
            int at=quad*16;
            for(int index:TRIANGLES) {
                clip(out,viewProjection,q[at+index*3]-eye[0],q[at+index*3+1]-eye[1],q[at+index*3+2]-eye[2],.00002);
                // Corner 0 and 3 are the run's start, 0 and 1 its lower edge.
                float tu=index==0||index==3?q[at+12]:q[at+14],tv=index<2?q[at+13]:q[at+15];
                out.putFloat(sprite[0]+tu/16f*(sprite[2]-sprite[0])).putFloat(sprite[3]-tv/16f*(sprite[3]-sprite[1])).putFloat(light);
            }
        }
        frameVertices+=mesh.count*6;
    }

    /^* Draws the frames added since the last call, with the block atlas kept as crisp as the blocks themselves. ^/
    void drawFrames(RenderTarget target,GpuTextureView atlas) {
        if(frameVertices==0)return;
        int count=frameVertices;
        frameVertices=0;
        draw(target,FRAME,atlas,RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST),null,count);
    }

    /^*
     * Fills what is behind the players in a Players Only reflection, as GlMirrorBackdrop does: after them, at
     * the far plane, on one rectangle a little larger than each mirror.
     * @param atlas the block atlas, and {@code sprite} the backdrop block's place in it; null when it is not a block
     ^/
    void backdrop(RenderTarget target,MirrorBackdrop backdrop,Path folder,GpuTextureView atlas,float[] sprite,float[] viewProjection,MirrorSurface surface,double[] eye,List<double[]> panels) {
        MirrorBackdrop.Kind kind=backdrop.kind;
        boolean block=kind==MirrorBackdrop.Kind.BLOCK&&sprite!=null;
        Picture picture=picture(kind,backdrop.image,folder);
        // A picture that cannot be read falls back to the colour instead of leaving the mirror empty.
        if(picture==null&&!block&&kind!=MirrorBackdrop.Kind.COLOR&&kind!=MirrorBackdrop.Kind.GRADIENT)kind=MirrorBackdrop.Kind.COLOR;
        double[] right=MirrorSurface.across(surface.nx,surface.ny,surface.nz,true),up=MirrorSurface.across(surface.nx,surface.ny,surface.nz,false);
        double out=surface.nx*surface.px+surface.ny*surface.py+surface.nz*surface.pz;
        float own=picture==null?1:(float)picture.width/picture.height;
        ByteBuffer data=reserve(panels.size()*6*BACKDROP_FLOATS);
        int count=0;
        for(double[] panel:panels) {
            double wide=panel[2]-panel[0],high=panel[3]-panel[1];
            if(wide<=0||high<=0)continue;
            // The mirror's own proportions, so round gradients stay round and pictures are not stretched.
            float mirror=(float)(wide/high),fitX,fitY;
            if(kind==MirrorBackdrop.Kind.GRADIENT) { fitX=mirror>1?mirror:1;fitY=mirror>1?1:1/mirror; }
            // Cover the mirror without stretching: the longer side of the picture is cropped.
            else { fitX=mirror>own?1:own/mirror;fitY=mirror>own?mirror/own:1; }
            // Block textures are counted from a whole block so they line up with the blocks of the world.
            double left=Math.floor(panel[0]),bottom=Math.floor(panel[1]),margin=GlMirrorBackdrop.MARGIN;
            for(int c=0;c<4;c++) {
                double a=c%2==0?panel[0]-margin:panel[2]+margin,b=c<2?panel[1]-margin:panel[3]+margin;
                int at=c*BACKDROP_FLOATS;
                for(int axis=0;axis<3;axis++)corner[at+axis]=(float)((axis==0?surface.nx:axis==1?surface.ny:surface.nz)*out+right[axis]*a+up[axis]*b-eye[axis]);
                corner[at+3]=(float)(a-left);corner[at+4]=(float)(b-bottom);
                corner[at+5]=(float)((a-panel[0])/wide*2-1);corner[at+6]=(float)((b-panel[1])/high*2-1);
                corner[at+7]=fitX;corner[at+8]=fitY;
            }
            // Corners 0 to 3 are bottom left, bottom right, top left, top right.
            for(int c:new int[]{0,1,3,0,3,2})for(int i=0;i<BACKDROP_FLOATS;i++)data.putFloat(corner[c*BACKDROP_FLOATS+i]);
            count+=6;
        }
        if(count==0) { vertices.clear();return; }
        float tint=kind==MirrorBackdrop.Kind.END?40/255f:.85f;
        uniforms.clear();
        for(float value:viewProjection)uniforms.putFloat(value);
        for(float value:MirrorMatrices.inverse(viewProjection))uniforms.putFloat(value);
        if(block)uniforms.putFloat(sprite[0]).putFloat(sprite[1]).putFloat(sprite[2]).putFloat(sprite[3]);
        else uniforms.putFloat(0).putFloat(0).putFloat(1).putFloat(1);
        if(kind==MirrorBackdrop.Kind.COLOR||kind==MirrorBackdrop.Kind.GRADIENT)color(backdrop.color);
        else uniforms.putFloat(tint).putFloat(tint).putFloat(tint).putFloat(1);
        color(backdrop.color2);
        // Whole cycles are dropped before the conversion so a long session keeps its precision.
        uniforms.putFloat((float)Math.toRadians(backdrop.angle)).putFloat((float)(System.nanoTime()/6e10*backdrop.speed%1.0)).putFloat(FAR).putFloat(0);
        uniforms.putInt(kind.ordinal()).putInt(backdrop.motion.ordinal()).putInt(backdrop.radial?1:0).putInt(0);
        uniforms.flip();
        GpuTextureView image=block||picture==null?atlas:picture.view;
        GpuSampler sampler=block?RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)
            :kind==MirrorBackdrop.Kind.END?RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST):RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        try(GpuBuffer block140=RenderSystem.getDevice().createBuffer(()->LABEL+" backdrop",GpuBuffer.USAGE_UNIFORM,uniforms)) {
            draw(target,BACKDROP,image,sampler,block140,count);
        }
    }

    /^*
     * Draws the settings screen over the main target, as GlMirrorUi does.
     * @param pixels the screen image, ARGB and premultiplied, or null when it has not changed since the last call
     * @param area where the preview's mirror goes: x, y, width, height in pixels from the top left
     * @param preview the reflection the preview shows, null when there is none yet
     * @param frame the mirror's bounds inside that reflection, in clip space
     ^/
    void screen(RenderTarget main,int[] pixels,int width,int height,int[] area,GpuTextureView preview,float[] frame) {
        if(pixels!=null)uploadScreen(pixels,width,height);
        if(screen==null)return;
        GpuSampler sampler=RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        if(preview!=null&&area[2]>0&&area[3]>0) {
            float x=area[0],y=area[1],w=area[2],h=area[3];
            quad(reserve(6*FLOATS),x/width*2-1,1-(y+h)/height*2,(x+w)/width*2-1,1-y/height*2,frame[0]*.5f+.5f,frame[1]*.5f+.5f,frame[2]*.5f+.5f,frame[3]*.5f+.5f,1);
            draw(main,PREVIEW,preview,sampler,null,6);
        }
        quad(reserve(6*FLOATS),-1,-1,1,1,0,1,1,0,0);
        draw(main,SCREEN,screen.view,sampler,null,6);
    }

    void release() {
        merged.clear();
        frameMeshes.clear();
        frameVertices=0;
        reloadPictures();
        if(screen!=null) { screen.close();screen=null; }
    }

    /^* Forgets backdrop pictures so edited files are read again. ^/
    void reloadPictures() {
        for(Picture picture:pictures.values())if(picture!=null)picture.close();
        pictures.clear();
    }

    private void uploadScreen(int[] pixels,int width,int height) {
        if(screen==null||screen.width!=width||screen.height!=height) {
            if(screen!=null)screen.close();
            screen=new Picture(RenderSystem.getDevice().createTexture(()->LABEL+" screen",GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,
                GpuFormat.RGBA8_UNORM,width,height,1,1),width,height);
        }
        // An ARGB int is the bytes B, G, R, A in memory; mirror_screen.fsh swaps them back.
        ByteBuffer bytes=ByteBuffer.allocateDirect(width*height*4).order(ByteOrder.nativeOrder());
        bytes.asIntBuffer().put(pixels,0,width*height);
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(screen.texture,bytes,0,0,0,0,width,height);
    }

    private Picture picture(MirrorBackdrop.Kind kind,String image,Path folder) {
        String key=GlMirrorBackdrop.pictureKey(kind,image);
        if(key==null)return null;
        if(pictures.containsKey(key))return pictures.get(key);
        BufferedImage read=GlMirrorBackdrop.picture(key,kind,image,folder);
        Picture loaded=null;
        if(read!=null) {
            int width=read.getWidth(),height=read.getHeight();
            ByteBuffer bytes=ByteBuffer.allocateDirect(width*height*4);
            for(int y=0;y<height;y++)for(int x=0;x<width;x++) {
                int argb=read.getRGB(x,y);
                bytes.put((byte)(argb>>16)).put((byte)(argb>>8)).put((byte)argb).put((byte)255);
            }
            bytes.flip();
            loaded=new Picture(RenderSystem.getDevice().createTexture(()->LABEL+" backdrop "+key,GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,
                GpuFormat.RGBA8_UNORM,width,height,1,1),width,height);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(loaded.texture,bytes,0,0,0,0,width,height);
        }
        pictures.put(key,loaded);
        return loaded;
    }

    private void color(int rgb) {
        uniforms.putFloat((rgb>>16&255)/255f).putFloat((rgb>>8&255)/255f).putFloat((rgb&255)/255f).putFloat(1);
    }

    private List<? extends MirrorGeometry> geometry(List<MirrorSurface> faces) {
        // Merging works on the block grid, so it is only for whole faces; small mirrors are cheap as they are.
        boolean grid=faces.size()>=16;
        for(MirrorSurface face:faces)grid&=face.whole;
        if(!grid)return faces;
        String key=faces.get(0).planeKey();
        Object[] cached=merged.get(key);
        if(cached==null||!((MirrorFaceSet)cached[0]).matches(faces)) {
            cached=new Object[]{new MirrorFaceSet(faces),MirrorPatch.merge(faces)};
            merged.put(key,cached);
        }
        @SuppressWarnings("unchecked") List<MirrorPatch> patches=(List<MirrorPatch>)cached[1];
        return patches;
    }

    private MirrorFrameMesh frameMesh(List<MirrorSurface> surfaces) {
        // The same key as GlMirrorFrames: every surface, so a mesh lives until its mirror changes.
        long hash=surfaces.size();
        for(MirrorSurface surface:surfaces)hash=hash*31+(surface.x*73856093L^surface.y*19349663L^surface.z*83492791L)+Double.doubleToLongBits(surface.a0+surface.b0*3+surface.a1*5+surface.b1*7);
        String key=surfaces.get(0).planeKey()+"/"+hash;
        MirrorFrameMesh mesh=frameMeshes.get(key);
        if(mesh==null) {
            if(frameMeshes.size()>128)frameMeshes.clear();
            frameMeshes.put(key,mesh=MirrorFrameMesh.build(surfaces));
        }
        return mesh;
    }

    /^* Writes the clip position of a point given relative to the eye, nudged towards the viewer by {@code bias}. ^/
    private static void clip(ByteBuffer out,float[] m,double x,double y,double z,double bias) {
        double cw=m[3]*x+m[7]*y+m[11]*z+m[15];
        out.putFloat((float)(m[0]*x+m[4]*y+m[8]*z+m[12]));
        out.putFloat((float)(m[1]*x+m[5]*y+m[9]*z+m[13]));
        out.putFloat((float)(m[2]*x+m[6]*y+m[10]*z+m[14]+cw*bias));
        out.putFloat((float)cw);
    }

    /^* Two triangles over a rectangle in clip space, with the texture coordinates of its bottom left and top right corners. ^/
    private static void quad(ByteBuffer out,float x0,float y0,float x1,float y1,float u0,float v0,float u1,float v1,float opaque) {
        float[] q={x0,y0,u0,v0, x1,y0,u1,v0, x1,y1,u1,v1, x0,y0,u0,v0, x1,y1,u1,v1, x0,y1,u0,v1};
        for(int at=0;at<24;at+=4)out.putFloat(q[at]).putFloat(q[at+1]).putFloat(0).putFloat(1).putFloat(q[at+2]).putFloat(q[at+3]).putFloat(opaque);
    }

    private ByteBuffer reserve(int floats) {
        vertices.clear();
        return grow(floats);
    }

    private ByteBuffer grow(int floats) {
        int needed=vertices.position()+floats*Float.BYTES;
        if(vertices.capacity()<needed) {
            ByteBuffer larger=ByteBuffer.allocateDirect(Math.max(needed,vertices.capacity()*2)).order(ByteOrder.nativeOrder());
            vertices.flip();
            larger.put(vertices);
            vertices=larger;
        }
        return vertices;
    }

    /^* Draws the vertices written since the last draw in a pass of its own on {@code target}. ^/
    private void draw(RenderTarget target,RenderPipeline pipeline,GpuTextureView texture,GpuSampler sampler,GpuBuffer uniformBlock,int count) {
        vertices.flip();
        // A closed buffer is destroyed once the GPU is done with it.
        try(GpuBuffer buffer=RenderSystem.getDevice().createBuffer(()->LABEL,GpuBuffer.USAGE_VERTEX,vertices);
            RenderPass pass=open(target)) {
            //? if >=26.4 {
            /^pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline,pass.activeSubpass()));
            pass.setUniform("Sampler0",texture,sampler);
            ^///?} else if >=26.3 {
            /^pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
            pass.setUniform("Sampler0",texture,sampler);
            ^///?} else {
            pass.setPipeline(pipeline);
            pass.bindTexture("Sampler0",texture,sampler);
            //?}
            if(uniformBlock!=null)pass.setUniform("MirrorBackdrop",uniformBlock);
            pass.setVertexBuffer(0,buffer.slice());
            pass.draw(count,1,0,0);
        } finally {
            vertices.clear();
        }
    }

    private static RenderPass open(RenderTarget target) {
        //? if >=26.4 {
        /^return RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->LABEL,RenderPassLayouts.COLOR_DEPTH,
            target.getColorTextureView(),Optional.empty(),target.getDepthTextureView(),OptionalDouble.empty());
        ^///?} else {
        return RenderSystem.getDevice().createCommandEncoder().createRenderPass(()->LABEL,
            target.getColorTextureView(),Optional.empty(),target.getDepthTextureView(),OptionalDouble.empty());
        //?}
    }
}
*///?}
