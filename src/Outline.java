package snowrain.mixin; import snowrain.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(Minecraft.class)
abstract class Outline {
 @com.llamalad7.mixinextras.injector.v2.WrapWithCondition(method="handleKeybinds",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;releaseUsingItem(Lnet/minecraft/world/entity/player/Player;)V"))
 private boolean nicGuardRelease(net.minecraft.client.multiplayer.MultiPlayerGameMode mode,Player player){
  return !Guard.holding(player);
 }
 @Unique private boolean menuHeld, snowHeld;
 @Unique private Object snowSession;
 @Inject(method="tick",at=@At("HEAD"))
 private void snowTick(CallbackInfo ci){
   Minecraft m=(Minecraft)(Object)this;
   boolean changedSession=snowSession!=m.getConnection();
   if(changedSession){snowSession=m.getConnection();Chests.reset();Client.start=System.nanoTime();}
   Chests.tick(m);
   boolean down=Prefs.valid(Prefs.espKey)&&InputConstants.isKeyDown(Prefs.espKey);
   if(Chests.active()&&down&&!snowHeld&&m.isWindowActive()&&m.gui.screen()==null&&m.player!=null){Prefs.enabled=!Prefs.enabled;Prefs.save();}
   boolean open=Prefs.valid(Prefs.menuKey)&&InputConstants.isKeyDown(Prefs.menuKey);
   if(((open&&!menuHeld)||Client.request)&&m.isWindowActive()&&m.gui.screen()==null&&m.player!=null){boolean edit=Client.request&&Client.editor;Client.request=Client.editor=false;m.gui.setScreen(edit?new Layout():new Menu());} if(m.player==null)Client.request=false;
   menuHeld=open; snowHeld=down;
   ChatKeys.tick(m,changedSession);
 }
 @Inject(method="shouldEntityAppearGlowing",at=@At("HEAD"),cancellable=true)
 private void snowGlow(Entity e,CallbackInfoReturnable<Boolean> ci){
   if(Targets.color(e)!=0) ci.setReturnValue(true);
 }
}
