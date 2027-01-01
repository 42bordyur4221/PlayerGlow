package com.orevision;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/** Liquid-glass combat configuration with independent five-step intensity controls. */
public final class OreVisionCombatScreen extends Screen {
    private final Screen parent;
    private static final String[] NAMES = {"KillAura", "AimAssist", "AutoClicker", "AutoShield", "AutoTotem", "AutoEat", "AutoHeal", "TargetHUD", "MobPriority"};
    private static final String[] IDS = {"killAura", "aimAssist", "autoClicker", "autoShield", "autoTotem", "autoEat", "autoHeal", "targetHud", "mobPriority"};
    private static final String[] DESCRIPTIONS = {
        "Атакует выбранные цели в обычной досягаемости",
        "Плавно помогает наводиться на цель",
        "Повторяет атаку, пока зажата кнопка мыши",
        "Поднимает щит при появлении угрозы",
        "Перемещает тотем в левую руку, если она свободна",
        "Использует еду при снижении сытости",
        "Использует золотое яблоко при низком здоровье",
        "Показывает здоровье и расстояние до цели",
        "Повышает приоритет опасных целей"
    };
    private int dragging = -1;

    public OreVisionCombatScreen(Screen parent) { super(Component.literal("PROVision Combat")); this.parent = parent; }
    @Override protected void init() { OreVisionCombat.load(); }

    private boolean enabled(int i) {
        return switch (i) {
            case 0 -> OreVisionCombat.killAura; case 1 -> OreVisionCombat.aimAssist;
            case 2 -> OreVisionCombat.autoClicker; case 3 -> OreVisionCombat.autoShield;
            case 4 -> OreVisionCombat.autoTotem; case 5 -> OreVisionCombat.autoEat;
            case 6 -> OreVisionCombat.autoHeal; case 7 -> OreVisionCombat.targetHud;
            default -> OreVisionCombat.mobPriority;
        };
    }
    private void setEnabled(int i, boolean v) {
        switch (i) {
            case 0 -> OreVisionCombat.killAura=v; case 1 -> OreVisionCombat.aimAssist=v;
            case 2 -> OreVisionCombat.autoClicker=v; case 3 -> OreVisionCombat.autoShield=v;
            case 4 -> OreVisionCombat.autoTotem=v; case 5 -> OreVisionCombat.autoEat=v;
            case 6 -> OreVisionCombat.autoHeal=v; case 7 -> OreVisionCombat.targetHud=v;
            default -> OreVisionCombat.mobPriority=v;
        }
        OreVisionCombat.save();
    }
    private int level(int i) {
        return switch(i) {
            case 0 -> OreVisionCombat.killAuraLevel; case 1 -> OreVisionCombat.aimAssistLevel;
            case 2 -> OreVisionCombat.autoClickerLevel; case 3 -> OreVisionCombat.autoShieldLevel;
            case 4 -> OreVisionCombat.autoTotemLevel; case 5 -> OreVisionCombat.autoEatLevel;
            case 6 -> OreVisionCombat.autoHealLevel; case 7 -> OreVisionCombat.targetHudLevel;
            default -> OreVisionCombat.mobPriorityLevel;
        };
    }
    private void setLevel(int i, int v) {
        v=Mth.clamp(v,1,5);
        switch(i) {
            case 0 -> OreVisionCombat.killAuraLevel=v; case 1 -> OreVisionCombat.aimAssistLevel=v;
            case 2 -> OreVisionCombat.autoClickerLevel=v; case 3 -> OreVisionCombat.autoShieldLevel=v;
            case 4 -> OreVisionCombat.autoTotemLevel=v; case 5 -> OreVisionCombat.autoEatLevel=v;
            case 6 -> OreVisionCombat.autoHealLevel=v; case 7 -> OreVisionCombat.targetHudLevel=v;
            default -> OreVisionCombat.mobPriorityLevel=v;
        }
        OreVisionCombat.save();
    }
    private int left() { return Math.max(16, width/2-300); }
    private int top() { return Math.max(12, height/2-285); }
    private int rowY(int i) { return top()+98+i*48; }
    private int sliderX() { return left()+310; }
    private int sliderW() { return 190; }
    private void updateSlider(double mx) {
        if(dragging<0) return;
        double p=Mth.clamp((mx-sliderX())/sliderW(),0.0,1.0);
        setLevel(dragging,1+(int)Math.round(p*4));
    }

    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        g.fill(0,0,width,height,0x99060812);
        int x=left(), y=top(), w=600, h=height<650?height-24:570;
        OreVisionGlass.panel(g,x,y,w,h,18,0x291D2030);
        g.fill(x,y,x+w,y+3,0xFF9B8CFF);
        g.drawString(font,"PROVision  /  COMBAT",x+20,y+16,0xFFF2F1F5,false);
        g.drawString(font,"Боевые ассистенты • независимая интенсивность 1–5",x+20,y+35,0xFFAAAAB4,false);
        g.drawString(font,"ОБЩИЙ ПРОФИЛЬ",x+20,y+62,0xFFAAAAB4,false);
        String[] preset={"Минимум","Слабый","Средний","Сильный","Экстрим"};
        int pw=76;
        for(int i=0;i<5;i++){
            int bx=x+160+i*(pw+5);
            OreVisionGlass.button(g,bx,y+56,pw,25,OreVisionCombat.globalPreset==i+1,0xFF9B8CFF);
            g.drawCenteredString(font,preset[i],bx+pw/2,y+65,0xFFF2F1F5);
        }
        g.drawString(font,"МОДУЛЬ",x+20,y+91,0xFFAAAAB4,false);
        g.drawString(font,"ИНТЕНСИВНОСТЬ",sliderX(),y+91,0xFFAAAAB4,false);
        for(int i=0;i<NAMES.length;i++){
            int ry=rowY(i);
            if(ry+42>y+h-42) break;
            OreVisionGlass.card(g,x+12,ry,w-24,42,enabled(i)?0xD9363344:0xB9232530, mx>=x+12&&mx<x+w-12&&my>=ry&&my<ry+42);
            g.drawString(font,NAMES[i],x+22,ry+6,0xFFF2F1F5,false);
            String desc=DESCRIPTIONS[i];
            if(font.width(desc)>260) desc=font.plainSubstrByWidth(desc,255)+"…";
            g.drawString(font,desc,x+22,ry+22,0xFFAAAAB4,false);
            int sw=190, sx=sliderX(), sy=ry+19, lv=level(i);
            g.fill(sx,sy,sx+sw,sy+5,0xFF444552);
            g.fill(sx,sy,sx+(sw*(lv-1)/4),sy+5,0xFF7669BD);
            int knob=sx+(sw*(lv-1)/4);
            OreVisionGlass.rounded(g,knob-5,sy-4,10,13,5,0xFFE8E2FF);
            g.drawString(font,lv+" / 5  "+OreVisionCombat.levelName(lv),sx,ry+4,0xFFC9BFFF,false);
            int tx=x+w-55, ty=ry+11;
            OreVisionGlass.button(g,tx,ty,35,20,enabled(i),0xFF9B8CFF);
            g.drawCenteredString(font,enabled(i)?"ON":"OFF",tx+17,ty+6,0xFFF2F1F5);
        }
        int fy=y+h-38;
        g.drawString(font,"Цели:",x+20,fy+8,0xFFAAAAB4,false);
        drawTarget(g,x+70,fy,"Игроки",OreVisionCombat.targetPlayers,0);
        drawTarget(g,x+170,fy,"Враждебные",OreVisionCombat.targetHostileMobs,1);
        drawTarget(g,x+300,fy,"Нейтральные",OreVisionCombat.targetNeutralMobs,2);
        OreVisionGlass.button(g,x+w-105,fy-3,85,25,true,0xFF9B8CFF);
        g.drawCenteredString(font,"Назад",x+w-62,fy+5,0xFFF2F1F5);
        super.render(g,mx,my,partial);
    }
    private void drawTarget(GuiGraphics g,int x,int y,String label,boolean active,int id){
        int ww=id==0?88: id==1?120:120;
        OreVisionGlass.button(g,x,y,ww,22,active,0xFF9B8CFF);
        g.drawCenteredString(font,label,x+ww/2,y+7,0xFFF2F1F5);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button!=0)return super.mouseClicked(mx,my,button);
        int x=left(),y=top(),w=600,h=height<650?height-24:570,fy=y+h-38;
        if(my>=y+56&&my<=y+81&&mx>=x+160&&mx<x+160+5*81){
            int p=Mth.clamp((int)((mx-(x+160))/81)+1,1,5); OreVisionCombat.applyPreset(p); return true;
        }
        for(int i=0;i<NAMES.length;i++){
            int ry=rowY(i); if(ry+42>y+h-42)break;
            if(mx>=x+w-58&&mx<=x+w-18&&my>=ry+7&&my<=ry+35){setEnabled(i,!enabled(i));return true;}
            if(mx>=sliderX()-5&&mx<=sliderX()+sliderW()+5&&my>=ry+10&&my<=ry+34){dragging=i;updateSlider(mx);return true;}
        }
        if(my>=fy-3&&my<=fy+22){
            if(mx>=x+70&&mx<=x+158)OreVisionCombat.targetPlayers=!OreVisionCombat.targetPlayers;
            else if(mx>=x+170&&mx<=x+290)OreVisionCombat.targetHostileMobs=!OreVisionCombat.targetHostileMobs;
            else if(mx>=x+300&&mx<=x+420)OreVisionCombat.targetNeutralMobs=!OreVisionCombat.targetNeutralMobs;
            else if(mx>=x+w-105&&mx<=x+w-20){if(minecraft!=null)minecraft.setScreen(parent);return true;}
            OreVisionCombat.save();return true;
        }
        return true;
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){if(button==0&&dragging>=0){updateSlider(mx);return true;}return super.mouseDragged(mx,my,button,dx,dy);}
    @Override public boolean mouseReleased(double mx,double my,int button){if(button==0)dragging=-1;return super.mouseReleased(mx,my,button);}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_ESCAPE){if(minecraft!=null)minecraft.setScreen(parent);return true;}return super.keyPressed(key,scan,mods);}
    @Override public void onClose(){if(minecraft!=null)minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
