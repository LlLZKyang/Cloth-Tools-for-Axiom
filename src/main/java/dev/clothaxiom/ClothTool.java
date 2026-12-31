package dev.clothaxiom;

import com.moulberry.axiomclientapi.*;
import com.moulberry.axiomclientapi.regions.*;
import com.moulberry.axiomclientapi.service.*;
import imgui.moulberry92.ImGui;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;
import java.lang.ref.WeakReference;
import com.moulberry.axiom.render.regions.ChunkedBlockRegion;
import com.moulberry.axiom.utils.RegionHelper;
import com.moulberry.axiom.world_modification.undo.AdditionalUndoOperation;

public final class ClothTool implements CustomTool {
    static final int LEFT_MOUSE=0, RIGHT_MOUSE=1;
    private final ToolService tools;
    private final RegionProvider regions;
    private final float[] spacing={1f},gravity={9.8f},windX={0},windY={0},windZ={0},stiffness={.97f},bend={.40f};
    private int selectedControl=-1;
    private WorldGizmo.Drag controlDrag;
    private AxiomNativeControls nativeControls;
    private boolean nativeRequested,nativeNeedsSync=true,nativeFailed;
    private boolean leftMouseDown;
    private int directLeftEvents=0;
    private String lastSelectResult="尚未点击";
    private boolean showInputDebug;
    private volatile WorldGizmo.Pick hoveredControl;
    private volatile V hoverDirection;
    private volatile long hoverTime;
    private int activeHandle=-2;
    private boolean gizmoRenderFailed=false;
    private boolean edgePinned=false, paused=true, collision=true, pinMode=false, rowMode=false,simulationStarted=false;
    private LoftGeometry.Mode surfaceMode=LoftGeometry.Mode.FLAT;
    private int activeLine=0;
    private ClothMesh mesh;
    private final List<V> anchors=new ArrayList<>();
    private final List<Integer> rowStarts=new ArrayList<>(List.of(0));
    private volatile V origin,direction,viewForward;
    private Level world;
    private BooleanRegion preview;
    private Set<Voxelizer.Cell> cells=Set.of();
    private Map<Voxelizer.Cell,Integer> profiles=Map.of();
    private boolean slabs=true,stairs=true,walls=true;
    private boolean dirty=true,previewHasMesh=false;
    private long lastFrame=0,lastPreview=0;
    private double accumulator=0,grabDistance;
    private int grabbed=-1;
    private String status="";
    public ClothTool(ToolService tools,RegionProvider regions){this.tools=tools;this.regions=regions;}
    @Override public String name(){return ToolbarIcon.TOOL_NAME;}
    public void enableLineModeByDefault(){rowMode=true;activeLine=0;}
    public void enableNativeControls(){nativeRequested=true;nativeNeedsSync=true;enableLineModeByDefault();}
    @Override public void reset(){
        sculpt=null;painting=false;brushView=new SculptView();
        undoExpected=0;
        if(nativeControls!=null){nativeControls.reset();nativeControls=null;}
        nativeNeedsSync=true;nativeFailed=false;
        if(mesh!=null)mesh.release();mesh=null;anchors.clear();rowStarts.clear();rowStarts.add(0);activeLine=0;grabbed=-1;
        world=null;origin=null;direction=null;viewForward=null;status="";paused=true;simulationStarted=false;pinMode=false;previewHasMesh=false;lastFrame=lastPreview=0;accumulator=0;dirty=true;cells=Set.of();profiles=Map.of();selectedControl=-1;controlDrag=null;activeHandle=-2;gizmoRenderFailed=false;leftMouseDown=false;hoveredControl=null;hoverDirection=null;hoverTime=0;
        if(preview!=null){preview.close();preview=null;}
    }
    private static V v(Vec3 p){
        if(p==null || !Double.isFinite(p.x()) || !Double.isFinite(p.y()) || !Double.isFinite(p.z()))return null;
        return new V(p.x(),p.y(),p.z());
    }
    private void updatePointer(IAxiomWorldRenderContext context){
        origin=context==null?null:v(context.position());
        viewForward=context instanceof com.moulberry.axiom.render.AxiomWorldRenderContext
            ?v(Vec3.directionFromRotation(context.xRot(),context.yRot())):null;
        V look=origin==null?null:v(tools.getLookDirection());
        // Native Axiom mouse direction is the same path used by its modeling tool.
        if(origin!=null&&AxiomInputBridge.isOurActiveTool()){
            V nativeRay=v(AxiomInputBridge.mouseRay(true));
            if(nativeRay!=null&&nativeRay.length()>1e-8)look=nativeRay;
        }
        direction=look!=null&&look.length()>1e-8&&Double.isFinite(look.length())?look.unit():null;
    }
    private boolean canExtrude(){
        return sculpt==null&&!simulationStarted&&!pinMode&&controlDrag==null&&
            (nativeControls==null||!nativeControls.grabbed());
    }
    boolean extrudePoint(){
        if(!canExtrude())return false;
        V mouse=v(AxiomInputBridge.mouseRay(true));
        if(mouse==null||origin==null||viewForward==null)return false;
        Minecraft client=Minecraft.getInstance();
        if(client==null||client.level==null)return false;
        if(world!=null&&world!=client.level){reset();return false;}
        world=client.level;
        return appendAirPoint(origin,viewForward,mouse);
    }
    // Intersect the live cursor ray with a camera-facing plane. Keeping
    // perpendicular depth avoids pulling edge-of-screen points toward the eye.
    boolean appendAirPoint(V eye,V forward,V mouse){
        if(!canExtrude()||eye==null||forward==null||mouse==null)return false;
        V ray=mouse.unit(),normal=forward.unit();
        double cosine=normal.dot(ray);
        if(!Double.isFinite(cosine)||cosine<1e-6)return false;
        int end=rowMode?lineEnd(activeLine):anchors.size();
        int ref=selectedControl>=0&&selectedControl<anchors.size()?selectedControl:end-1;
        if(ref<0&&!anchors.isEmpty())ref=anchors.size()-1;
        double depth=ref<0?8:anchors.get(ref).sub(eye).dot(normal);
        if(depth<.25)depth=8;
        V target=eye.add(ray.mul(depth/cosine));
        addAnchor(target);
        return true;
    }
    private V hitAnchor(){
        BlockHitResult hit=tools.raycastBlock();
        if(hit==null||hit.getType()!=HitResult.Type.BLOCK)return null;
        var d=hit.getDirection();var p=hit.getBlockPos();
        // Use exact 3D target face center alongside the clicked block.
        return new V(p.getX()+.5+.63*d.getStepX(),p.getY()+.5+.63*d.getStepY(),p.getZ()+.5+.63*d.getStepZ());
    }
    private List<List<V>> controlRows(){
        List<List<V>> result=new ArrayList<>();
        for(int i=0;i<rowStarts.size();i++){
            int end=i+1<rowStarts.size()?rowStarts.get(i+1):anchors.size();
            result.add(new ArrayList<>(anchors.subList(rowStarts.get(i),end)));
        }
        return result;
    }
    private int lineEnd(int line){return line+1<rowStarts.size()?rowStarts.get(line+1):anchors.size();}
    private int lineSize(int line){return lineEnd(line)-rowStarts.get(line);}
    private int lineOf(int point){
        if(point<0||point>=anchors.size())return -1;
        for(int line=0;line<rowStarts.size();line++)
            if(point>=rowStarts.get(line)&&point<lineEnd(line))return line;
        return -1;
    }
    private void followSelectedLine(){
        if(rowMode&&selectedControl>=0){
            int line=lineOf(selectedControl);
            if(line>=0)activeLine=line;
        }
    }
    boolean selectLine(int line){
        if(!rowMode||line<0||line>=rowStarts.size())return false;
        activeLine=line;selectedControl=lineSize(line)>0?lineEnd(line)-1:-1;
        controlDrag=null;nativeNeedsSync=true;
        status="正在编辑第 "+(line+1)+" 条线，右键贴面加点，E 在空中加点。";
        return true;
    }
    private List<List<V>> profileGuides(){
        if(!rowMode)return List.of(anchors);
        List<List<V>> out=new ArrayList<>();
        for(List<V> line:controlRows())out.add(LoftGeometry.guide(line,surfaceMode));
        return out;
    }
    boolean deleteLine(){
        if(!rowMode||activeLine<0||activeLine>=rowStarts.size())return false;
        int start=rowStarts.get(activeLine),end=lineEnd(activeLine),count=end-start;
        anchors.subList(start,end).clear();
        if(rowStarts.size()==1){rowStarts.set(0,0);activeLine=0;}
        else{
            rowStarts.remove(activeLine);
            for(int i=activeLine;i<rowStarts.size();i++)rowStarts.set(i,rowStarts.get(i)-count);
            activeLine=Math.min(activeLine,rowStarts.size()-1);
        }
        selectedControl=lineSize(activeLine)>0?lineEnd(activeLine)-1:-1;
        controlDrag=null;nativeNeedsSync=true;rebuildMesh();return true;
    }
    void chooseSurfaceMode(LoftGeometry.Mode mode){
        if(!rowMode){rowMode=true;rowStarts.clear();rowStarts.add(0);activeLine=0;nativeNeedsSync=true;}
        surfaceMode=mode;rebuildMesh();
    }
    private void clearMesh(){
        if(mesh!=null)mesh.release();mesh=null;grabbed=-1;simulationStarted=false;paused=true;previewHasMesh=false;dirty=true;
        if(preview!=null){preview.close();preview=null;}cells=Set.of();profiles=Map.of();
    }
    /** Always rebuild as a static editing preview. Physics starts only from the separate button. */
    private boolean rebuildMesh(){
        clearMesh();
        List<List<V>> complete=List.of();
        if(rowMode){
            // Incomplete/new lines do not erase the surface from already-completed profiles.
            complete=controlRows().stream().filter(line->line.size()>=2).toList();
            if(complete.size()<2){
                status="右键或按 E 给当前线添加点，至少两条线各有两个点才会生成曲面。";return false;
            }
        }else if(anchors.size()<3){status="沿轮廓选择至少三个点，自动预览曲面。";return false;}
        try{
            mesh=rowMode?ClothMesh.loft(complete,spacing[0],surfaceMode,edgePinned):ClothMesh.polygon(anchors,spacing[0],edgePinned);
            // Modeling points describe geometry, not physical attachments.
            // Only an explicit edge lock or manually pinned vertices should remain fixed.
            if(!edgePinned)mesh.clearPins();
        }catch(IllegalArgumentException e){status=e.getMessage();return false;}
        grabbed=-1;paused=true;dirty=true;previewHasMesh=false;lastFrame=0;accumulator=0;
        status="建面完成（尚未运行物理）。可继续编辑、直接放置或开始布料模拟。";
        return true;
    }
    private boolean startSimulation(){
        if(mesh==null){status="请先建出有效曲面。";return false;}
        if(!simulationStarted){
            simulationStarted=true;paused=false;grabbed=-1;controlDrag=null;lastFrame=0;accumulator=0;dirty=true;
            status=mesh.pinnedCount()==0?"自由落体模拟已启动，所有顶点均参与物理。":"布料模拟已启动（存在手动固定点）。";
        }else{paused=!paused;accumulator=0;dirty=true;if(paused){mesh.release();grabbed=-1;}status=paused?"布料模拟已暂停。":"布料模拟继续。";}
        return true;
    }
    private void returnToAnchors(){
        if(mesh!=null)mesh.release();grabbed=-1;pinMode=false;nativeNeedsSync=true;rebuildMesh();
        status=mesh!=null?"已恢复建面形状，可继续选点。":status;
    }
    static boolean validWorldCoordinate(V a){
        return a!=null&&Double.isFinite(a.x())&&Double.isFinite(a.y())&&Double.isFinite(a.z())
            &&Math.abs(a.x())<=30_000_000&&Math.abs(a.z())<=30_000_000&&Math.abs(a.y())<=4096;
    }
    private boolean validPoint(V a,int replace){
        if(!validWorldCoordinate(a)){status="无效世界坐标。";return false;}
        for(int i=0;i<anchors.size();i++)if(i!=replace){
            double d=a.sub(anchors.get(i)).length();
            if(!Double.isFinite(d)||d<.5){status="控制点不能重复，最小间距为0.5格。";return false;}
        }
        return true;
    }
    private boolean addAnchor(V a){
        if(anchors.size()>=LoftGeometry.MAX_POINTS){status="最多选择"+LoftGeometry.MAX_POINTS+"个控制点。";return false;}
        if(!validPoint(a,-1))return false;
        int at=rowMode?lineEnd(activeLine):anchors.size();
        anchors.add(at,a);
        if(rowMode)for(int i=activeLine+1;i<rowStarts.size();i++)rowStarts.set(i,rowStarts.get(i)+1);
        selectedControl=at;controlDrag=null;nativeNeedsSync=true;rebuildMesh();return true;
    }
    private boolean addRow(){
        if(!rowMode||rowStarts.size()>=LoftGeometry.MAX_LINES){status="最多"+LoftGeometry.MAX_LINES+"条控制线。";return false;}
        rowStarts.add(anchors.size());activeLine=rowStarts.size()-1;
        selectedControl=-1;controlDrag=null;nativeNeedsSync=true;rebuildMesh();
        status="第 "+(activeLine+1)+" 条线：右键贴面加点，E 在空中加点；各条线尽量保持同一方向。";return true;
    }
    private void removeAnchor(int index){
        if(index<0||index>=anchors.size())return;
        int line=rowMode?lineOf(index):0;
        anchors.remove(index);
        if(rowMode){
            for(int i=line+1;i<rowStarts.size();i++)rowStarts.set(i,rowStarts.get(i)-1);
            activeLine=line;
            selectedControl=lineSize(line)>0?Math.min(index,lineEnd(line)-1):-1;
        }else selectedControl=Math.min(index,anchors.size()-1);
        controlDrag=null;nativeNeedsSync=true;rebuildMesh();
    }
    public boolean deleteSelectedPoint(){
        if(sculpt!=null)return true;
        if(simulationStarted){returnToAnchors();return true;}
        if(selectedControl<0)return false;
        removeAnchor(selectedControl);return true;
    }
    private void undoAnchor(){
        if(rowMode){
            if(lineSize(activeLine)>0){removeAnchor(lineEnd(activeLine)-1);return;}
            if(rowStarts.size()>1){deleteLine();return;}
        }else if(!anchors.isEmpty()){removeAnchor(anchors.size()-1);return;}
        status="当前没有可撤销的控制点。";
    }
    @Override public boolean callUseTool(){
        if(sculpt!=null)return true;
        Minecraft client=Minecraft.getInstance();Level current=client==null?null:client.level;
        if(current==null)return false;
        if(world!=null&&world!=current)reset();
        world=current;
        if(!simulationStarted&&!pinMode){
            // Axiom calls callUseTool for its placement action. A left press is reserved for gizmos.
            if(!nativeRequested&&(controlDrag!=null||(tools.isMouseDown(LEFT_MOUSE)&&!tools.isMouseDown(RIGHT_MOUSE))))return true;
            // A right click on a white marker is a selection-only fallback, never a drag.
            V nativeRay=v(AxiomInputBridge.mouseRay(false));
            V ray=nativeRay!=null&&nativeRay.length()>1e-8?nativeRay.unit():direction;
            if(!nativeRequested&&selectExistingForPlacement(ray))return true;
            V a=hitAnchor();if(a==null){status="请瞄准方块表面，或按 E 在空中加点。";return true;}
            addAnchor(a);return true;
        }
        if(mesh==null){status="请先建面。";return true;}
        if(origin==null||direction==null){status="请将鼠标移入游戏画面。";return true;}
        int idx=mesh.nearestRay(origin,direction,1.2);
        if(idx<0){status="请瞄准布面预览进行拖拽或固定。";return true;}
        if(pinMode){mesh.pin(idx,!mesh.isPinned(idx));dirty=true;status="已切换固定状态。";return true;}
        grabbed=idx;grabDistance=Math.max(.2,mesh.p[idx].sub(origin).dot(direction));
        mesh.grab(idx,mesh.p[idx]);paused=false;status="拖拽布料中，松开鼠标释放。";return true;
    }
    @Override public boolean callDelete(){
        if(sculpt!=null)return sculptHistory(false);
        if(anchors.isEmpty())return false;
        controlDrag=null;
        if(simulationStarted)returnToAnchors();else undoAnchor();return true;
    }
    private Sculpt sculpt;
    private boolean painting;
    private SculptView brushView=new SculptView();
    void enterSculpt(){
        if(mesh==null)return;
        releaseLeftAction();
        paused=true;mesh.release();grabbed=-1;pinMode=false;
        if(sculpt==null)sculpt=new Sculpt(mesh);
        painting=true;brushView.blocks=false;nativeNeedsSync=true;
        status="雕刻中，布料模拟已暂停。";
    }
    void finishSculpt(){
        if(sculpt==null)return;
        releaseLeftAction();painting=false;dirty=true;
        status="已保留雕刻。可继续雕刻或确认生成方块。";
    }
    boolean sculptHistory(boolean forward){
        if(sculpt==null)return false;
        sculpt.history(forward);dirty=true;
        return true;
    }
    private void sculptFrame(Minecraft client){
        V ray=v(AxiomInputBridge.mouseRay(true));
        if(ray!=null)ray=ray.unit();
        Sculpt.Hit hit=painting?sculpt.pick(origin,ray):null;
        boolean down=AxiomInputBridge.physicalLeftDown(client);
        Sculpt.Sheet before=sculpt.current;
        if(painting&&hit!=null&&!brushView.adjust&&(brushView.pressed||down&&!brushView.down)&&sculpt.prior==null){
            sculpt.begin(hit,brushView.ctrl,brushView.shift,ray);
        }else if(painting&&down&&origin!=null&&ray!=null&&sculpt.prior!=null){
            sculpt.move(origin,ray,hit);
        }
        if(!down||ray==null||!painting)sculpt.end();
        brushView.down=down;brushView.pressed=false;
        if(before!=sculpt.current)dirty=true;
        if(painting&&origin!=null&&client!=null&&client.levelRenderer!=null){
            try(var scope=client.levelRenderer.collectPerFrameRenderThreadGizmos()){
                brushView.draw(sculpt.current,hit,origin,sculpt.radius);
            }
        }
    }
    private void materialOptions(){
            ImGui.textWrapped("平滑放置（优先使用同材质变体）");
            if(ImGui.checkbox("半砖",slabs)){slabs=!slabs;dirty=true;previewHasMesh=false;}
            ImGui.sameLine();
            if(ImGui.checkbox("楼梯",stairs)){stairs=!stairs;dirty=true;previewHasMesh=false;}
            ImGui.sameLine();
            if(ImGui.checkbox("墙",walls)){walls=!walls;dirty=true;previewHasMesh=false;}
    }
    private void sculptOptions(){
        ImGui.textWrapped(painting?"布料雕刻":"雕刻结果 · 方块预览");
        if(!status.isEmpty())ImGui.textWrapped(status);
        if(painting)brushView.options(sculpt);
        if(ImGui.button("撤销笔画"))sculptHistory(false);
        ImGui.sameLine();
        if(ImGui.button("重做笔画"))sculptHistory(true);
        if(ImGui.button("清除褶皱")){sculpt.clear();dirty=true;}
        ImGui.textWrapped("顶点："+sculpt.current.p().length+" | 可撤销："+sculpt.undo.size());
        if(painting){
            if(ImGui.button("完成雕刻"))finishSculpt();
        }else{
            materialOptions();
            if(ImGui.button("继续雕刻"))enterSculpt();
            if(ImGui.button("确认生成方块"))callConfirm();
        }
        if(ImGui.button("放弃雕刻，返回原布面")){
            releaseLeftAction();painting=false;sculpt=null;dirty=true;nativeNeedsSync=true;
            status="已恢复雕刻前的布面。";
        }
    }
    private int undoExpected;
    private long undoDeadline;

    // Capture per placement, never intercept Ctrl+Z for unrelated world edits.
    AdditionalUndoOperation placementUndo(int count){
        List<V> points=List.copyOf(anchors);
        List<Integer> starts=List.copyOf(rowStarts);
        int line=activeLine,selected=selectedControl;
        boolean lines=rowMode,edges=edgePinned,simulated=simulationStarted,collide=collision;
        boolean useSlabs=slabs,useStairs=stairs,useWalls=walls;
        float step=spacing[0],g=gravity[0],wx=windX[0],wy=windY[0],wz=windZ[0],stretch=stiffness[0],curve=bend[0];
        LoftGeometry.Mode mode=surfaceMode;
        Sculpt.Backup saved=sculpt==null?null:sculpt.backup();
        ClothMesh.Frame frame=new ClothMesh.Frame(mesh);
        return ()->{
            if(!anchors.isEmpty())return;
            reset();
            anchors.addAll(points);
            rowStarts.clear();rowStarts.addAll(starts);
            activeLine=line;selectedControl=selected;
            rowMode=lines;surfaceMode=mode;edgePinned=edges;collision=collide;
            slabs=useSlabs;stairs=useStairs;walls=useWalls;
            spacing[0]=step;gravity[0]=g;windX[0]=wx;windY[0]=wy;windZ[0]=wz;stiffness[0]=stretch;bend[0]=curve;
            if(!rebuildMesh())return;
            frame.apply(mesh);
            if(saved!=null)sculpt=new Sculpt(saved);
            simulationStarted=simulated;
            paused=true;
            // Client chunk updates can arrive after the history callback.
            undoExpected=count;
            undoDeadline=System.nanoTime()+3_000_000_000L;
            status=simulated?"已撤销放置，模拟已暂停。可继续模拟或恢复初始曲面。":"已撤销放置，可继续编辑控制点。";
        };
    }
    @Override public boolean callConfirm(){
        if(painting){finishSculpt();return true;}
        if(anchors.isEmpty())return false;
        if(mesh==null){status="请完成有效建面后再放置。";return true;}
        controlDrag=null;
        Minecraft client=Minecraft.getInstance();
        if(client==null||client.level!=world||world==null){status="没有可编辑的世界。";return true;}
        paused=true;mesh.release();grabbed=-1;
        if(simulationStarted&&dirty&&!updatePreview())return true;
        if(preview==null||!previewHasMesh||dirty){status="预览尚未完成，请等待轮廓出现后确认。";dirty=true;return true;}
        BlockState material=tools.getActiveBlock();
        if(material==null||material.isAir()){status="请先选择非空气方块材质。";return true;}
        SmoothBlocks palette=new SmoothBlocks(material,slabs,stairs,walls);
        ChunkedBlockRegion region=new ChunkedBlockRegion();
        BlockRegion change=region;
        Set<Voxelizer.Cell> available=new LinkedHashSet<>();
        for(var c:cells){
            BlockPos pos=new BlockPos(c.x(),c.y(),c.z());
            if(!world.isOutsideBuildHeight(pos)&&world.hasChunkAt(pos)&&world.getBlockState(pos).isAir())available.add(c);
        }
        for(var c:available){
            BlockState state=palette.resolve(c,profiles.getOrDefault(c,0),available);
            change.addBlock(c.x(),c.y(),c.z(),state);
        }
        if(change.isEmpty()){status="当前没有可放置的空方块。";return true;}
        WeakReference<Level> submittedWorld=new WeakReference<>(world);
        AdditionalUndoOperation undo=placementUndo(available.size());
        RegionHelper.pushBlockRegionChange(region,null,"布料建面（"+available.size()+" 个方块）",0,
            ()->client.execute(()->{
                Level level=submittedWorld.get();
                if(level==null || client.level!=level || !anchors.isEmpty())return;
                undo.perform();
                world=level;
            }));
        reset();status="已生成曲面方块，按 Ctrl+Z 返回编辑。";return true;
    }
    @Override public void render(IAxiomWorldRenderContext context){
        updatePointer(context);
        if(anchors.isEmpty()){
            // Track the button even before the first control point, so a held press never starts a drag.
            if(context!=null&&origin!=null)leftMouseDown=tools.isMouseDown(LEFT_MOUSE);
            return;
        }
        Minecraft client=Minecraft.getInstance();
        Level current=client==null?null:client.level;
        if(world!=null&&current!=world){reset();return;}
        long now=System.nanoTime();
        if(sculpt!=null)sculptFrame(client);
        boolean nativeFrame=sculpt!=null||updateNativeControls(context);
        if(!nativeFrame){
            boolean leftDown=context!=null&&origin!=null&&(AxiomInputBridge.isOurActiveTool()?AxiomInputBridge.physicalLeftDown(client):tools.isMouseDown(LEFT_MOUSE));
            updateControlInput(leftDown);
        }
        if(mesh!=null&&simulationStarted){
            if(grabbed>=0){
                if(!tools.isMouseDown(RIGHT_MOUSE)||origin==null||direction==null){mesh.release();grabbed=-1;status="已释放。";}
                else{
                    V target=origin.add(direction.mul(grabDistance));
                    // No radius restriction around the first control point. Only reject invalid world coordinates.
                    if(validWorldCoordinate(target))mesh.moveGrab(target);
                }
            }
            double elapsed=lastFrame==0?0:Math.min(.05,(now-lastFrame)/1e9);lastFrame=now;
            if(!paused){
                accumulator=Math.min(.05,accumulator+elapsed);
                BlockCollider collider=collision&&world!=null?new BlockCollider(world):null;
                while(accumulator>=1.0/60){
                    mesh.step(1.0/60,gravity[0],new V(windX[0],windY[0],windZ[0]),stiffness[0],bend[0],6,collider);
                    accumulator-=1.0/60;dirty=true;
                }
            } else accumulator=0;
        }
        if(undoExpected>0 && (now>undoDeadline || !paused || cells.size()>=undoExpected))undoExpected=0;
        boolean retryUndo=undoExpected>0 && now-lastPreview>250_000_000L;
        if((!painting||brushView.blocks)&&(retryUndo || dirty&&(preview==null||now-lastPreview>120_000_000L||paused&&!painting))){
            updatePreview();lastPreview=now;
        }
        if(context!=null&&origin!=null){
            if((!painting||brushView.blocks)&&preview!=null)preview.render(context,Vec3.ZERO,Effects.OUTLINE|Effects.BLUE);
            if(!nativeFrame&&!simulationStarted&&!pinMode&&client!=null&&client.levelRenderer!=null&&!gizmoRenderFailed){
                // Minecraft 26.3's render-thread collector restores its previous scoped collector on close.
                // If Axiom renders after the vanilla collection stage, these draw on the next frame.
                int handle=-2, hoveredPoint=-1;
                if(controlDrag!=null)handle=activeHandle;
                else if(direction!=null){
                    WorldGizmo.Pick hover=WorldGizmo.pick(anchors,selectedControl,origin,direction,WorldGizmo.MAX_DEPTH);
                    hoveredControl=hover;hoverDirection=direction;hoverTime=System.nanoTime();
                    if(hover!=null){
                        if(hover.axis()==-1)hoveredPoint=hover.index();
                        if(hover.index()==selectedControl)handle=hover.axis();
                    }
                }
                try(var scope=client.levelRenderer.collectPerFrameRenderThreadGizmos()){
                    GizmoRenderer.submit(anchors,profileGuides(),!rowMode,selectedControl,handle,hoveredPoint,origin);
                }catch(RuntimeException|LinkageError e){
                    gizmoRenderFailed=true;status="移动手柄渲染异常，请重新选择工具并反馈日志。";
                    System.err.println("[Cloth Tools] Gizmo rendering unavailable: "+e);
                }
            }
        }
    }
    private synchronized boolean updateNativeControls(IAxiomWorldRenderContext context){
        if(!nativeRequested||nativeFailed||simulationStarted||pinMode||
            !(context instanceof com.moulberry.axiom.render.AxiomWorldRenderContext nativeContext))return false;
        try{
            if(nativeControls==null){nativeControls=new AxiomNativeControls();nativeNeedsSync=true;}
            if(nativeNeedsSync||nativeControls.size()!=anchors.size()){
                nativeControls.initialize(anchors,selectedControl);nativeNeedsSync=false;
            }
            // Exactly the native modelling lifecycle: update hit state and transforms, then draw.
            nativeControls.update(nativeContext);
            syncNativePositions();
            nativeControls.render(nativeContext);
            if(!anchors.isEmpty()){
                var client=Minecraft.getInstance();
                if(client!=null&&client.levelRenderer!=null){
                    try(var scope=client.levelRenderer.collectPerFrameRenderThreadGizmos()){
                        GizmoRenderer.guides(profileGuides(),!rowMode,rowMode?activeLine:-1);
                    }
                }
            }
            return true;
        }catch(RuntimeException|LinkageError ex){
            nativeFailed=true;status="原生移动组件不可用，已回退独立手柄。";
            System.err.println("[Cloth Tools] Native GizmoList unavailable: "+ex);
            return false;
        }
    }
    synchronized void syncNativePositions(){
        if(nativeControls==null)return;
        selectedControl=nativeControls.active();followSelectedLine();
        boolean changed=false;
        for(int i=0;i<anchors.size();i++){
            V point=nativeControls.position(i);
            if(point.sub(anchors.get(i)).length()<1e-7)continue;
            if(validPoint(point,i)){anchors.set(i,point);changed=true;}
            else nativeControls.restore(i,anchors.get(i));
        }
        if(changed){
            rebuildMesh();
            status="正在移动第 "+(selectedControl+1)+" 个控制点，曲面实时更新。";
        }
    }
    public synchronized boolean nativeLeftClick(){
        if(sculpt!=null){brushView.pressed=painting;return true;}
        if(simulationStarted||pinMode||anchors.isEmpty())return false;
        if(nativeRequested&&!nativeFailed&&nativeControls!=null&&!nativeNeedsSync){
            directLeftEvents++;
            boolean used=nativeControls.click();
            selectedControl=nativeControls.active();followSelectedLine();
            lastSelectResult=used?"Axiom 原生选点已处理":"Axiom 未命中移动组件";
            if(used)status=selectedControl>=0?"已选中第 "+(selectedControl+1)+" 个控制点。":"已取消选中。";
            return used;
        }
        return handleLeftAction(AxiomInputBridge.mouseRay(false));
    }
    /** Native event path; a complete click between two renders still selects the correct point. */
    public synchronized boolean handleLeftAction(Vec3 freshRay){
        if(sculpt!=null){brushView.pressed=painting;return true;}
        if(simulationStarted||pinMode||anchors.isEmpty()||origin==null)return false;
        if(controlDrag!=null&&leftMouseDown)return true;
        directLeftEvents++; // same press observed by both hooks
        V look=v(freshRay);
        if(look!=null&&look.length()>1e-8)direction=look.unit();
        // Axiom can grab the cursor for camera rotation on left-down. The previous rendered
        // hover is authoritative for a just-hovered white marker if that changes the event ray.
        WorldGizmo.Pick recent=hoveredControl;
        if(recent!=null&&recent.axis()==-1&&hoverDirection!=null&&System.nanoTime()-hoverTime<100_000_000L){
            WorldGizmo.Pick current=direction==null?null:WorldGizmo.pick(anchors,selectedControl,origin,direction,WorldGizmo.MAX_DEPTH);
            if(current==null||current.index()!=recent.index()||current.axis()!=-1)direction=hoverDirection;
        }
        if(direction==null){lastSelectResult="未获得鼠标射线";return false;}
        leftMouseDown=true;
        boolean hit=beginWorldControlDrag();
        if(!hit){leftMouseDown=false;lastSelectResult="收到左键，但未命中控制点或手柄";}
        else lastSelectResult="命中第 "+(selectedControl+1)+" 个点";
        return hit;
    }
    public synchronized void releaseLeftAction(){
        if(sculpt!=null){sculpt.end();brushView.pressed=brushView.down=false;}
        if(controlDrag!=null){controlDrag=null;status="控制点移动结束。";}
        leftMouseDown=false;
    }
    synchronized boolean selectExistingForPlacement(V ray){
        if(origin==null||ray==null)return false;
        WorldGizmo.Pick pick=WorldGizmo.pick(anchors, -1, origin,ray,WorldGizmo.MAX_DEPTH);
        if(pick==null)return false;
        selectedControl=pick.index();followSelectedLine();controlDrag=null;activeHandle=-2;
        status="已选中第 "+(selectedControl+1)+" 个控制点。用左键拖动箭头。";
        return true;
    }
    /** Only a fresh left press can begin selection/dragging. Moving over GUI cancels, never jumps. */
    synchronized void updateControlInput(boolean down){
        boolean pressed=down&&!leftMouseDown;
        leftMouseDown=down;
        if(simulationStarted||pinMode||anchors.isEmpty()){
            controlDrag=null;return;
        }
        if(controlDrag!=null){
            if(!down||origin==null||direction==null){
                controlDrag=null;status="控制点移动结束。";
            }else{
                V changed=controlDrag.position(origin,direction);
                if(changed!=null)applyControlPosition(selectedControl,changed);
            }
            return;
        }
        if(pressed&&origin!=null&&direction!=null)beginWorldControlDrag();
    }
    /** Click a control point or one of its three world-space axis handles instead of the GUI. */
    private boolean beginWorldControlDrag(){
        if(origin==null||direction==null)return false;
        // Overlay controls are intentionally selectable through the cloth preview and terrain.
        WorldGizmo.Pick pick=WorldGizmo.pick(anchors,selectedControl,origin,direction,WorldGizmo.MAX_DEPTH);
        if(pick==null)return false;
        selectedControl=pick.index();followSelectedLine();
        activeHandle=pick.axis();
        controlDrag=WorldGizmo.begin(anchors.get(selectedControl),pick.axis(),origin,direction);
        status=pick.axis()<0?"已选中第 "+(selectedControl+1)+" 个控制点：可拖动中心、三轴或平面手柄。":
            pick.axis()<3?"正在沿 "+WorldGizmo.LABELS[pick.axis()]+" 轴移动控制点。":"正在沿 "+WorldGizmo.LABELS[pick.axis()]+" 平面移动控制点。";
        return true;
    }
    private boolean applyControlPosition(int i,V changed){
        if(i<0||i>=anchors.size()||changed==null||changed.equals(anchors.get(i)))return false;
        if(!validPoint(changed,i))return false;
        anchors.set(i,changed);nativeNeedsSync=true;rebuildMesh();
        if(mesh!=null)status="正在移动控制点，曲面实时更新。";
        return true;
    }
    private boolean updatePreview(){
        Set<Voxelizer.Cell> next=new LinkedHashSet<>();
        try{
            if(mesh!=null){
                boolean smooth=slabs||stairs||walls;
                Voxelizer.Surface output=sculpt==null?mesh::triangles:sculpt.current;
                profiles=smooth?Voxelizer.profiles(output):Map.of();
                Set<Voxelizer.Cell> sampled=smooth?profiles.keySet():Voxelizer.surface(output);
                if(world!=null){
                    BlockCollider blocks=new BlockCollider(world);
                    next=blocks.visible(sampled,profiles,simulationStarted&&collision);
                }
            }
        }catch(IllegalStateException e){
            paused=true;dirty=false;previewHasMesh=false;status=e.getMessage();
            if(preview!=null)status+=" 已保留上一帧预览，当前不可提交。";
            return false;
        }
        if(preview==null||!next.equals(cells)){
            BooleanRegion replacement=regions.createBoolean();
            for(var c:next)replacement.add(c.x(),c.y(),c.z());
            if(preview!=null)preview.close();preview=replacement;cells=next;
        }
        dirty=false;previewHasMesh=mesh!=null;return true;
    }
    @Override public void displayImguiOptions(){
        ImGui.text("by b站LlLZK校长");
        if(sculpt!=null){sculptOptions();return;}
        if(mesh!=null&&ImGui.button("布料雕刻")){enterSculpt();return;}
        ClothPanelIcon.draw();
        ImGui.sameLine();
        ImGui.text("多点建面 · 布料模拟");
        ImGui.textWrapped("建面：右键贴面加点，E 在空中加点，左键选择，按住左键拖动白色控制点、红绿蓝箭头或三个平面方片，曲面实时更新。布料模拟需要手动启动。");
        if(!status.isEmpty())ImGui.textWrapped(status);
        ImGui.separator();
        if(!simulationStarted){
            String modeLabel=rowMode?surfaceMode.label:"轮廓建面";
            if(ImGui.beginCombo("建面模式",modeLabel)){
                for(LoftGeometry.Mode mode:LoftGeometry.Mode.values())
                    if(ImGui.selectable(mode.label,rowMode&&surfaceMode==mode))chooseSurfaceMode(mode);
                if(ImGui.selectable("轮廓建面（闭合边界）",!rowMode)){
                    rowMode=false;rowStarts.clear();rowStarts.add(0);activeLine=0;nativeNeedsSync=true;rebuildMesh();
                }
                ImGui.endCombo();
            }
            if(rowMode){
                ImGui.textWrapped(surfaceMode==LoftGeometry.Mode.BEZIER?
                    "贝塞尔控制线会影响曲面形状；中间控制点不一定在曲面上。":
                    "每条线按相同方向选点，相邻线之间生成曲面。");
                if(ImGui.button("添加线"))addRow();
                ImGui.sameLine();if(ImGui.button("删除当前线"))deleteLine();
                if(ImGui.beginCombo("当前编辑线","第 "+(activeLine+1)+" 条线 ("+lineSize(activeLine)+" 点)")){
                    for(int i=0;i<rowStarts.size();i++)
                        if(ImGui.selectable("第 "+(i+1)+" 条线 ("+lineSize(i)+" 点)##line"+i,i==activeLine))selectLine(i);
                    ImGui.endCombo();
                }
                ImGui.textWrapped("线："+rowStarts.size()+" / "+LoftGeometry.MAX_LINES+"；右键向当前线加点，左键选中任意线上的点。");
            }else ImGui.textWrapped("沿外轮廓按顺序选择至少三个点。");
            boolean geom=ImGui.sliderFloat("网格间距",spacing,.65f,2.0f);
            if(ImGui.checkbox("固定外边界（可选）",edgePinned)){edgePinned=!edgePinned;geom=true;}
            if(geom&&!anchors.isEmpty())rebuildMesh();
            ImGui.textWrapped("控制点："+anchors.size()+" / "+LoftGeometry.MAX_POINTS+(selectedControl>=0?"；当前选中第 "+(selectedControl+1)+" 个":""));
            if(ImGui.checkbox("鼠标诊断",showInputDebug))showInputDebug=!showInputDebug;
            if(showInputDebug)ImGui.textWrapped((nativeRequested&&!nativeFailed?"Axiom 原生 GizmoList | ":"独立移动组件 | ")+"直接左键事件："+directLeftEvents+" | "+lastSelectResult+" | 射线："+(direction==null?"无":"有效")+" | 当前抓取："+(controlDrag==null?"无":"有"));
            if(!anchors.isEmpty()){
                if(ImGui.button(rowMode?"撤销当前线最后一点":"撤销最后一个点"))undoAnchor();
                ImGui.sameLine();if(ImGui.button("清空控制点"))reset();
            }
        }
        if(mesh!=null){
            ImGui.separator();
            ImGui.textWrapped("布料模拟：默认整张布自由掉落，建面控制点不会固定布料。");
            if(mesh.pinnedCount()>0&&ImGui.button("解除全部固定点")){
                mesh.clearPins();grabbed=-1;edgePinned=false;dirty=true;status="已解除全部固定点。";
            }
            if(ImGui.checkbox("编辑固定点（右键切换）",pinMode)){pinMode=!pinMode;controlDrag=null;}
            if(ImGui.button(!simulationStarted?"开始布料模拟":paused?"继续布料模拟":"暂停布料模拟"))startSimulation();
            if(simulationStarted){
                if(ImGui.button("恢复初始曲面"))returnToAnchors();
                ImGui.sameLine();if(ImGui.button("重新布料模拟")){if(rebuildMesh())startSimulation();}
            }
            ImGui.sliderFloat("重力",gravity,0,22);
            ImGui.sliderFloat("风力（世界X轴）",windX,-15,15);
            ImGui.sliderFloat("风力（世界Y轴）",windY,-15,15);
            ImGui.sliderFloat("风力（世界Z轴）",windZ,-15,15);
            ImGui.sliderFloat("拉伸刚度",stiffness,.35f,1);
            ImGui.sliderFloat("弯曲刚度",bend,0,1);
            if(ImGui.checkbox("方块碰撞",collision)){collision=!collision;dirty=true;}
            materialOptions();
            ImGui.textWrapped("顶点："+mesh.p.length+" | 固定点："+mesh.pinnedCount()+" | 预览方块："+cells.size());
            if(ImGui.button("确认生成方块"))callConfirm();
        }
    }
}
