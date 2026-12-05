#ifndef ESP_HACKS_H
#define ESP_HACKS_H

#include "socket.h"
#include "Color.h"
#include "items.h"
#include "backends/ModsLoader.h"

int clrLineA, clrLineR, clrLineG, clrLineB;
int clrLineBotA, clrLineBotR, clrLineBotG, clrLineBotB;
Color clrEnemy, clrLine, clrLineBot, clrEdge, clrBox, clrAlert, clr, clrTeam, clrDist, clrHealth, clrText, grenadeColor, clrDistance;
float h, w, x, y, z, magic_number, mx, my, top, bottom, textsize, mScale, skelSize, LineSize;
// aimbotmode=1, openState=-1(OFF), aimT=-1, aimingState=3, ignoreBot=false(OFF),
// tracingStatus=false, priority=1, pour=false, aimingRange=200, aimingDist=200,
// aimingSpeed=200, touchSpeed=19, recCompe=19, aimBullet=-1(OFF), ignoreAi=false,
// Smoothing=0, InputInversion=false, touchSize=0, touchX=0, touchY=0, recCompe1=0, recCompe2=0
Options options{1, -1, -1, 3, false, false, 1, false, 200, 200, 200, 19, 19, -1, false, 0, false, 0, 0, 0, 0, 0, {0}, false, false, false, false, false, false};
OtherFeature otherFeature{false, false, false, false};

int botCount, playerCount;
Response response;
Request request;
char extra[30];
char text[100];
int hCounter = 50;

// ======================== AIMBOT WORKING FIX ========================
// Get nearest enemy properly using Crosshair Distance and Visibility check
int GetNearestEnemy(int screenWidth, int screenHeight) {
    int nearestIdx = -1;
    float nearestDist = 99999.0f;
    float centerX = screenWidth / 2.0f;
    float centerY = screenHeight / 2.0f;

    for (int i = 0; i < response.PlayerCount; i++) {
        PlayerData &p = response.Players[i];
        if (p.Health <= 0) continue;
        if (options.ignoreBot && p.isBot) continue;
        if (p.HeadLocation.z == 1.0f) continue; // off-screen
        
        // Scope Aimbot Glitch Fix: Target selection MUST prioritize visible enemies
        // If aimbot mode is "Aim When Scope", only lock on visible targets
        if (options.aimingState == 2 && !p.isVisible) continue;

        // Use precise bone location if available for better distance calculation
        float targetX = p.Bone.isBone ? p.HeadLocation.x : p.HeadLocation.x;
        float targetY = p.Bone.isBone ? p.HeadLocation.y : p.HeadLocation.y;

        float dx = targetX - centerX;
        float dy = targetY - centerY;
        float dist2D = sqrtf(dx * dx + dy * dy);

        // Aimbot FOV Range Check
        float visualRange = (float)options.aimingRange * 2.5f;
        if (dist2D > visualRange) continue;

        // Aimbot Distance Filter
        if (options.aimingDist > 0 && p.Distance > options.aimingDist) continue;

        // Aimbot Priority: 1 = Crosshair Distance (default), 2 = Distance to Player
        if (options.priority == 2) {
            if (p.Distance < nearestDist) {
                nearestDist = p.Distance;
                nearestIdx = i;
            }
        } else {
            if (dist2D < nearestDist) {
                nearestDist = dist2D;
                nearestIdx = i;
            }
        }
    }
    return nearestIdx;
}

// ======================== SMART BULLET TRACK & AIMBOT FIX ========================
// Improved coordinate mapping to prevent 'above head' glitch and make it 'smart'
Vec2 GetBulletTrackPos(PlayerData &player, int aimbotmode) {
    Vec2 targetPos;
    
    // Smart Target Selection: Randomize slightly between Head, Neck and Chest for 'Normal' feel
    // This prevents 100% headshots which looks 'too hard'
    // Fixed: Removed per-frame bone switching to prevent target jumping/shaking
    int smartMode = aimbotmode;

    // Default to Head if bone data is missing
    targetPos.x = player.HeadLocation.x;
    targetPos.y = player.HeadLocation.y;

    if (player.Bone.isBone) {
        if (smartMode == 0) { // Head
            targetPos.x = player.HeadLocation.x;
            // Slight adjustment to center of head to prevent 'above head' glitch
            // Usually HeadLocation is the very top, so we move it down a bit
            targetPos.y = player.HeadLocation.y + (player.Distance > 100 ? 1.0f : 2.0f);
        }
        else if (smartMode == 1) { // Neck
            targetPos.x = player.Bone.neck.x;
            targetPos.y = player.Bone.neck.y;
        }
        else if (smartMode == 2) { // Chest
            targetPos.x = player.Bone.cheast.x;
            targetPos.y = player.Bone.cheast.y;
        }
        else if (smartMode == 3) { // Pelvis
            targetPos.x = player.Bone.pelvis.x;
            targetPos.y = player.Bone.pelvis.y;
        }
    }
    
    // Fallback and Safety check
    if (targetPos.x <= 0 || targetPos.y <= 0) {
        targetPos.x = player.HeadLocation.x;
        targetPos.y = player.HeadLocation.y;
    }
    
    return targetPos;
}

Color colorByDistance (int distance, int alpha) {
    Color clrDistance;
    if (distance < 150)
        clrDistance = Color(255,0,0, alpha); // Paas hone par Lal
    if (distance < 300)
        clrDistance = Color(242,169,0, alpha); // Beech me Orange
    if (distance < 600)
        clrDistance = Color(0,180,0, alpha); // Door hone par Hara
    return clrDistance;
}

bool isOutsideSafeZone (Vec2 pos, Vec2 screen) {
    if (pos.y < 0) return true;
    if (pos.x > screen.x) return true;
    if (pos.y > screen.y) return true;
    return pos.x < 0;
}

std::string playerstatus (int GetEnemyState) {
    switch (GetEnemyState) {
        case 520: case 544: case 656: case 521: case 528: case 3145736:
            return "Aiming";
        default:
            return "";
    }
}

Vec2 calculatePosition (const Vec2 &center, float radius, float angleDegrees) {
    float angleRadians = angleDegrees * (M_PI / 180.0f);
    float x = center.x + radius * cos(angleRadians);
    float y = center.y + radius * sin(angleRadians);
    return Vec2(x, y);
}

float getDisplayAngle(Vec2 position, Vec2 screen) {
    float centerX = screen.x / 2;
    float centerY = screen.y / 2;
    return atan2(position.y - centerY, position.x - centerX) * (180.0 / M_PI);
}

bool colorPosCenter (float sWidth, float smMx, float sHeight, float posT, float eWidth, float emMx, float eHeight, float posB) {
    return (sWidth >= smMx && sHeight >= posT && eWidth <= emMx && eHeight <= posB);
}

Vec2 pushToScreenBorder (const Vec2 &location, const Vec2 &screen, float offset, float scale = 2.0f) {
    Vec2 center(screen.x / 2, screen.y / 2);
    float angle = atan2(location.y - center.y, location.x - center.x) * (180.0f / M_PI);
    return calculatePosition(center, offset * scale, angle);
}

// ======================== RADAR ========================
void DrawRadar(ESP canvas, Vec2 Location, Vec2 Pos, float Size, Color clr, int TeamID) {
    float shiftX = 300.0f;
    float shiftY = 300.0f;
    float radarMinX = Pos.x - Size / 2 + shiftX;
    float radarMaxX = Pos.x + Size / 2 + shiftX;
    float radarMinY = Pos.y - Size / 2 + shiftY;
    float radarMaxY = Pos.y + Size / 2 + shiftY;
    Location.x = std::max(radarMinX, std::min(Location.x + shiftX, radarMaxX));
    Location.y = std::max(radarMinY, std::min(Location.y + shiftY, radarMaxY));
    canvas.DrawTransRoundRect(Color::White(30), {shiftX - Size, shiftY - Size},{shiftX + Size, shiftY + Size});
    canvas.DrawTransRoundRect(Color::White(255), {shiftX - Size/20, shiftY - Size/20},{shiftX + Size/20, shiftY + Size/20});
    canvas.DrawFillCircle(Color(clr.r, clr.g, clr.b, 255), Location, Size / 10, 0.5);
    if (isPlayerName) {
        canvas.DrawText(Color::White(255), std::to_string(TeamID).c_str(), Location, Size / 10);
    }
}

// ======================== PILL-STYLE ENEMY COUNTER ========================
// Exact match of image: [ 0 Real ] [ 4 Bot ] - pill/badge style
void DrawPillCounter(ESP esp, int screenWidth, int screenHeight, int realCount, int botCount_) {
    // Pill dimensions and position - top center of screen
    float pillH = screenHeight / 28.0f;          // pill height
    float pillPad = screenHeight / 60.0f;         // inner padding
    float fontSize = screenHeight / 40.0f;        // text size
    float gap = screenHeight / 120.0f;            // gap between pills
    float pillW_real = screenHeight / 8.0f;       // width of Real pill
    float pillW_bot  = screenHeight / 8.0f;       // width of Bot pill
    float totalW = pillW_real + gap + pillW_bot;
    float startX = (screenWidth - totalW) / 2.0f;
    float startY = screenHeight / 18.0f;          // Y position from top

    // ---- REAL pill (Red background) ----
    float rx1 = startX;
    float ry1 = startY;
    float rx2 = startX + pillW_real;
    float ry2 = startY + pillH;

    // Red filled pill background
    esp.DrawFilledRoundRect(Color(220, 30, 30, 230), Vec2(rx1, ry1), Vec2(rx2, ry2));
    // White border
    esp.DrawCurveRect(Color::White(120), 1.0f, Vec2(rx1, ry1), Vec2(rx2, ry2));

    // Number (count) in white, bold-style - left side of pill
    char realNum[8];
    sprintf(realNum, "%d", realCount);
    float numX_real = rx1 + pillW_real * 0.28f;
    float textY = ry1 + pillH * 0.72f;
    esp.DrawText(Color::White(255), realNum, Vec2(numX_real, textY), fontSize * 1.1f);

    // "Real" label - right side of pill
    float labelX_real = rx1 + pillW_real * 0.68f;
    esp.DrawText(Color::White(220), "Real", Vec2(labelX_real, textY), fontSize * 0.85f);

    // ---- BOT pill (Dark grey/slate background) ----
    float bx1 = startX + pillW_real + gap;
    float by1 = startY;
    float bx2 = bx1 + pillW_bot;
    float by2 = startY + pillH;

    // Dark grey filled pill background
    esp.DrawFilledRoundRect(Color(60, 65, 75, 230), Vec2(bx1, by1), Vec2(bx2, by2));
    // White border
    esp.DrawCurveRect(Color::White(120), 1.0f, Vec2(bx1, by1), Vec2(bx2, by2));

    // Number (count) in white - left side of pill
    char botNum[8];
    sprintf(botNum, "%d", botCount_);
    float numX_bot = bx1 + pillW_bot * 0.28f;
    esp.DrawText(Color::White(255), botNum, Vec2(numX_bot, textY), fontSize * 1.1f);

    // "Bot" label - right side of pill
    float labelX_bot = bx1 + pillW_bot * 0.68f;
    esp.DrawText(Color::White(220), "Bot", Vec2(labelX_bot, textY), fontSize * 0.85f);
}

void DrawESP (ESP esp, int screenWidth, int screenHeight) {

    if (!g_Token.empty()) {
        if (!g_Auth.empty()) {
            if (g_Token == g_Auth) {

                esp.DrawTextName(Color::Green(255), "RATS CHEAT |", Vec2(screenWidth / 2, screenHeight - 25), screenHeight / 40);
                
                request.ScreenHeight = screenHeight;
                request.ScreenWidth = screenWidth;
                request.options = options;
                request.otherFeature = otherFeature;
                request.Mode = InitMode;

                botCount = 0, playerCount = 0;
                send((void *) &request, sizeof(request));
                receive((void *) &response);
                // Fixed: Static scaling to prevent UI elements from resizing during jitter
                static float fixedScale = 0.0f;
                if (fixedScale == 0.0f) fixedScale = screenHeight / 1080.0f;
                float mScaleY = fixedScale;
                mScale = fixedScale;
                skelSize = (mScale * 1.5f);
                float BoxSize = (mScaleY * 2.0f);
                textsize = screenHeight / 50.0f;
                Vec2 screen(screenWidth, screenHeight);
                
                if (response.Success) {
                    // ======================== AIMBOT WORKING ========================
                    // Sync aimbot/bullet options to request
                    request.options.openState  = options.openState;
                    request.options.aimBullet  = options.aimBullet;
                    request.options.aimingRange = options.aimingRange;
                    request.options.aimingDist  = options.aimingDist;
                    request.options.aimbotmode  = options.aimbotmode;
                    request.options.priority    = options.priority;
                    request.options.aimingState = options.aimingState;
                    request.options.aimingSpeed = options.aimingSpeed;
                    request.options.touchSpeed  = options.touchSpeed;
                    request.options.recCompe    = options.recCompe;
                    request.options.recCompe1   = options.recCompe1;
                    request.options.recCompe2   = options.recCompe2;
                    request.options.pour        = options.pour;
                    request.options.ignoreBot   = options.ignoreBot;
                    request.options.Smoothing   = options.Smoothing;
                    request.options.prediction  = options.prediction;

                    // ======================== BULLET TRACK & AIMBOT WORKING ========================
                    bool isAimbotActive = (options.openState == 0);
                    bool isBulletTrackActive = (options.aimBullet == 0);
                    
                    if (isAimbotActive || isBulletTrackActive) {
                        int nearestIdx = GetNearestEnemy(screenWidth, screenHeight);
                        if (nearestIdx >= 0) {
                            PlayerData &nearestPlayer = response.Players[nearestIdx];
                            Vec2 aimTarget = GetBulletTrackPos(nearestPlayer, options.aimbotmode);
                            
                            // Send target coordinates to backend daemon for memory injection
                            request.Mode = HackMode;
                            // Re-sync exact target coordinates into options to be sent via socket
                            request.options.touchX = aimTarget.x;
                            request.options.touchY = aimTarget.y;
                            // Add target ID/distance for backend verification
                            request.options.aimingDist = nearestPlayer.Distance;
                            
                            // Visuals for Bullet Track
                            if (isBulletTrackActive) {
                                Vec2 screenCenter(screenWidth / 2.0f, screenHeight / 2.0f);
                                // Smart Smoothing for touch coordinates to make it 'Normal'
                                // We use a dynamic smooth factor to make it look less robotic
                                // Fixed: Removed rand() to prevent UI/Aimbot jittering/shaking
                                float smoothFactor = 0.15f; 
                                static float lastTouchX = 0, lastTouchY = 0;
                                if (lastTouchX == 0) { lastTouchX = aimTarget.x; lastTouchY = aimTarget.y; }
                                
                                // Smart Bullet Track: Stable smoothing for consistent UI
                                request.options.touchX = lastTouchX + (aimTarget.x - lastTouchX) * smoothFactor;
                                request.options.touchY = lastTouchY + (aimTarget.y - lastTouchY) * smoothFactor;
                                
                                lastTouchX = request.options.touchX;
                                lastTouchY = request.options.touchY;

                                // Draw bullet track line: center -> target (bright cyan)
                                esp.DrawLine(Color(0, 220, 255, 200), mScaleY * 2.0f, screenCenter, Vec2(request.options.touchX, request.options.touchY));
                                // Draw target lock circle at aim point
                                esp.DrawCircle(Color(0, 220, 255, 255), Vec2(request.options.touchX, request.options.touchY), screenHeight / 50.0f / std::max(1.0f, (float)nearestPlayer.Distance / 100.0f), 2.0f);
                            }
                            
                            // Visuals for Aimbot
                            if (isAimbotActive) {
                                // Draw aim lock indicator (green cross)
                                float crossSize = screenHeight / 40.0f;
                                esp.DrawLine(Color(0, 255, 0, 200), mScaleY * 2.5f,
                                    Vec2(aimTarget.x - crossSize, aimTarget.y),
                                    Vec2(aimTarget.x + crossSize, aimTarget.y));
                                esp.DrawLine(Color(0, 255, 0, 200), mScaleY * 2.5f,
                                    Vec2(aimTarget.x, aimTarget.y - crossSize),
                                    Vec2(aimTarget.x, aimTarget.y + crossSize));
                                // Lock circle
                                esp.DrawCircle(Color(0, 255, 0, 255), aimTarget, crossSize * 0.8f, 2.0f);
                            }
                        } else {
                            // Reset touch coords if no enemy found
                            request.options.touchX = -1;
                            request.options.touchY = -1;
                        }
                    }

                    for (int i = 0; i < response.PlayerCount; i++) {
                        PlayerData Player = response.Players[i];
                        x = Player.HeadLocation.x;
                        y = Player.HeadLocation.y;
                        sprintf(extra, "%0.0fM", Player.Distance);
                        
                        // Fixed: Advanced smoothing for FOV and Distance to eliminate all gyro-induced jitter
                        static float smoothedFov = 0.0f;
                        if (smoothedFov <= 0.0f || smoothedFov > 180.0f) smoothedFov = response.fov;
                        if (response.fov > 0) smoothedFov = smoothedFov + (response.fov - smoothedFov) * 0.05f; // Slower smoothing for more stability
                        
                        static float lastDist[100] = {0}; // Cache distances for smoothing
                        if (i < 100) {
                            if (lastDist[i] == 0) lastDist[i] = response.Players[i].Distance;
                            lastDist[i] = lastDist[i] + (response.Players[i].Distance - lastDist[i]) * 0.1f;
                        }
                        float currentDist = (i < 100) ? lastDist[i] : response.Players[i].Distance;

                        float magic_number = (currentDist * smoothedFov);
                        float namewidht = (screenWidth / 6.0f) / magic_number;
                        float pp2 = namewidht / 2.0f;
                        float mx = (screenWidth / 4.0f) / magic_number;
                        float my = (screenWidth / 1.38f) / magic_number;
                        
                        // Vertical stability fix
                        float top = y - my + (screenWidth / 1.7f) / magic_number;
                        float bottom = response.Players[i].Bone.lAn.y + my - (screenWidth / 1.7f) / magic_number;
                        clrDist = colorByDistance((int) Player.Distance, 255);
                        clrAlert = _clrID((int) Player.TeamID, 80);
                        clrTeam = _clrID((int) Player.TeamID, 150);
                        clr = _clrID((int) Player.TeamID, 200);
                        Vec2 location(x, y);
                        float textsize = screenHeight / 50;
                        
                        bool isBot = response.Players[i].isBot;
                        bool isVisible = response.Players[i].isVisible;
                        if (isBot) {
                            botCount++;
                            if (isVisible) {
                                clr = Color(30, 232, 222, 255);  // Cyan
                                clrEdge = Color(0, 255, 0, 255);
                                clrLine = Color(0, 255, 0, 255);
                            } else {
                                clr = Color(30, 232, 222, 180);
                                clrEdge = Color(255, 0, 0, 255);
                                clrLine = Color(255, 0, 0, 255);
                            }
                            clrEnemy = Color::White(255);
                            clrBox = Color::White(255);
                            clrText = Color::Black(255);
                        } else {
                            playerCount++;
                            if (isVisible) {
                                clr = Color(255, 0, 0, 255);
                                clrEdge = Color(0, 255, 0, 255);
                                clrLine = Color(0, 255, 0, 255);
                            } else {
                                clr = Color(255, 165, 0, 200);
                                clrEdge = Color(255, 0, 0, 255);
                                clrLine = Color(255, 0, 0, 255);
                            }
                            clrEnemy = clrDist;
                            clrBox = Color::Orange(255);
                            clrText = Color::White(255);
                        }
                        
                        if (isRadar) {
                            DrawRadar(esp, Player.RadarLocation, request.radarPos,request.radarSize, clr, Player.TeamID);
                        }
                        
                        if (response.Players[i].HeadLocation.z != 1) { // On Screen
                            if (x > -50 && x < screenWidth + 50) {
                                if (isSkeleton && Player.Bone.isBone) {
                                    float skelSize = (mScaleY * 1.5f);
                                    Color skelClr = isVisible ? Color::Green(255) : Color::Red(255);
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.neck.x, response.Players[i].Bone.neck.y),Vec2(response.Players[i].Bone.cheast.x, response.Players[i].Bone.cheast.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.cheast.x, response.Players[i].Bone.cheast.y),Vec2(response.Players[i].Bone.pelvis.x, response.Players[i].Bone.pelvis.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.neck.x, response.Players[i].Bone.neck.y),Vec2(response.Players[i].Bone.lSh.x, response.Players[i].Bone.lSh.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.neck.x, response.Players[i].Bone.neck.y),Vec2(response.Players[i].Bone.rSh.x, response.Players[i].Bone.rSh.y));
                                    esp.DrawLine(skelClr, skelSize, Vec2(response.Players[i].Bone.lSh.x, response.Players[i].Bone.lSh.y),Vec2(response.Players[i].Bone.lElb.x, response.Players[i].Bone.lElb.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.rSh.x, response.Players[i].Bone.rSh.y),Vec2(response.Players[i].Bone.rElb.x, response.Players[i].Bone.rElb.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.lElb.x, response.Players[i].Bone.lElb.y),Vec2(response.Players[i].Bone.lWr.x, response.Players[i].Bone.lWr.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.rElb.x, response.Players[i].Bone.rElb.y),Vec2(response.Players[i].Bone.rWr.x, response.Players[i].Bone.rWr.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.pelvis.x, response.Players[i].Bone.pelvis.y),Vec2(response.Players[i].Bone.lTh.x, response.Players[i].Bone.lTh.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.pelvis.x, response.Players[i].Bone.pelvis.y),Vec2(response.Players[i].Bone.rTh.x, response.Players[i].Bone.rTh.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.lTh.x, response.Players[i].Bone.lTh.y),Vec2(response.Players[i].Bone.lKn.x, response.Players[i].Bone.lKn.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.rTh.x, response.Players[i].Bone.rTh.y),Vec2(response.Players[i].Bone.rKn.x, response.Players[i].Bone.rKn.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.lKn.x, response.Players[i].Bone.lKn.y),Vec2(response.Players[i].Bone.lAn.x, response.Players[i].Bone.lAn.y));
                                    esp.DrawLine(skelClr, skelSize,Vec2(response.Players[i].Bone.rKn.x, response.Players[i].Bone.rKn.y),Vec2(response.Players[i].Bone.rAn.x, response.Players[i].Bone.rAn.y));
                                }

                                // Player Box
                                if (isPlayerBox) {
                                   esp.DrawLine(clrBox, BoxSize,Vec2(x + pp2, top),Vec2(x + namewidht, top));
                                   esp.DrawLine(clrBox, BoxSize,Vec2(x - pp2, top),Vec2(x - namewidht, top));
                                   esp.DrawLine(clrBox, BoxSize,Vec2(x + namewidht, top),Vec2(x + namewidht, top + pp2));
                                   esp.DrawLine(clrBox, BoxSize,Vec2(x - namewidht, top),Vec2(x - namewidht, top + pp2));
                                   // bottom
                                   esp.DrawLine(clrBox, BoxSize,Vec2(x + pp2, bottom),Vec2(x + namewidht, bottom));
                                   esp.DrawLine(clrBox, BoxSize,Vec2(x - pp2, bottom),Vec2(x - namewidht, bottom));
                                   esp.DrawLine(clrBox, BoxSize,Vec2(x - namewidht, bottom),Vec2(x - namewidht, bottom - pp2));
                                   esp.DrawLine(clrBox, BoxSize,Vec2(x + namewidht, bottom),Vec2(x + namewidht, bottom - pp2));
                                }

                                if (isPlayerLine){
                                    float LineSize = (mScaleY * 1.5f);
                                    Color lineClr = isVisible ? Color::Green(255) : Color::Red(255);
                                    esp.DrawLine(lineClr, LineSize, Vec2(screenWidth / 2, 80), Vec2(x, top));
                                }
                                
                                Color finalClr = isVisible ? Color::Green(255) : Color::Red(255);
                                clrLine = finalClr;
                                clrEdge = finalClr;
                                clr = finalClr;
                                
                                if (isPlayerHealth) {
                                    float healthLength = screenWidth / 60;
                                    if (healthLength < mx)
                                        healthLength = mx;

                                    if (Player.Health <= 5)
                                        clrHealth = Color(255, 0, 0);
                                    else if (Player.Health < 40)
                                        clrHealth = Color(255, 255, 0);
                                    else
                                        clrHealth = Color(0, 255, 0);
                                    
                                    if (Player.Health == 0) {
                                        esp.DrawText(Color(255, 0, 0), "Knocked", Vec2(x, top - screenHeight / 200), textsize);
                                    } else {
                                        esp.DrawFilledRect(clrHealth,Vec2(x - healthLength, top - screenHeight / 100),Vec2(x - healthLength + (2 * healthLength) * Player.Health / 100, top - screenHeight / 200));
                                        esp.DrawRect(Color(0, 0, 0), screenHeight / 660,Vec2(x - healthLength, top - screenHeight / 100),Vec2(x + healthLength, top - screenHeight / 200));
                                    }
                                }
                                
                                if (isPlayerName) {
                                    if (response.Players[i].Health > 0) {
                                        std::string playerName = response.Players[i].isBot ? "BOT" : (char*)response.Players[i].PlayerNameByte;
                                        if (response.Players[i].isBot) {
                                            esp.DrawText(Color::White(255), playerName.c_str(), Vec2(x, bottom + screenHeight / 60), textsize);
                                        } else {
                                            esp.DrawName(Color::White(255), playerName.c_str(), Vec2(x, bottom + screenHeight / 60), textsize);
                                        }
                                    } else {
                                        esp.DrawText(Color::Red(255), "KNOCKED", Vec2(x, bottom + screenHeight / 60), textsize);
                                    }
                                }
                                
                                if (isPlayerNation) {
                                    if (response.Players[i].Health > 0) {
                                        esp.DrawNation(Color(255, 255, 255, 255),response.Players[i].PlayerNation,Vec2(x - -10, top - -7), 28);
                                    }
                                }
                                
                                if (isPlayerHead){
                                   esp.DrawCircle(Color::Green(255), Vec2(response.Players[i].HeadLocation.x, response.Players[i].HeadLocation.y), screenHeight / 45 / magic_number, 1.5f);
                                }
                                
                                if (isPlayerDistance && response.Players[i].Health > 0) {
                                    sprintf(extra, "[%0.0f m]", response.Players[i].Distance);
                                    esp.DrawText(Color::Yellow(255), extra, Vec2(x, bottom + screenHeight / 30), textsize);
                                }
                                
                                if (isPlayerWeapon && response.Players[i].Weapon.isWeapon && response.Players[i].Health > 0) {
                                    esp.DrawWeapon(Color(247, 244, 200), response.Players[i].Weapon.id, response.Players[i].Weapon.ammo, response.Players[i].Weapon.ammo, Vec2(x, bottom + screenHeight / 23), textsize);
                                }
                                
                                if (Player.isVisible) {
                                    if (playerstatus(Player.StatusPlayer) == "Aiming") {
                                        esp.DrawTexture(Color::Yellow(255)," Player Aiming at you !",Vec2(screenWidth / 2, screenHeight / 4.3),screenHeight / 30);
                                    }
                                }
                            } //OnScreen

                            if (is360Alert) {
                                if (response.Players[i].HeadLocation.z == 1.0f) {
                                    if (x > screenWidth - screenWidth / 12)
                                        x = screenWidth - screenWidth / 120;
                                    else if (x < screenWidth / 120)
                                        x = screenWidth / 12;
                                    if (y < screenHeight / 1) {
                                        esp.DrawFilledCircle(Color(255, 0, 0, 80), Vec2(0, y),screenHeight / 18);
                                        sprintf(extra, "%0.0f m", response.Players[i].Distance);
                                        esp.DrawText(Color(180, 250, 181, 200), extra,Vec2(screenWidth / 80, y), textsize);
                                    } else {
                                        esp.DrawFilledCircle(Color(255, 0, 0, 80), Vec2(0, y),screenHeight / 18);
                                        sprintf(extra, "%0.0f m", response.Players[i].Distance);
                                        esp.DrawText(Color(180, 250, 181, 200), extra,Vec2(screenWidth / 80, y), textsize);
                                    }
                                } else if (x < -screenWidth / 10 || x > screenWidth + screenWidth / 10) {
                                    if (y > screenHeight - screenHeight / 12)
                                        y = screenHeight - screenHeight / 120;
                                    else if (y < screenHeight / 120) y = screenHeight / 12;
                                    if (x > screenWidth / 2) {
                                        esp.DrawFilledCircle(Color(255, 0, 0, 80), Vec2(0, y),screenHeight / 18);
                                        sprintf(extra, "%0.0f m", response.Players[i].Distance);
                                        esp.DrawText(Color(180, 250, 181, 200), extra,Vec2(screenWidth / 80, y), textsize);
                                    } else {
                                        esp.DrawFilledCircle(Color(255, 0, 0, 80), Vec2(0, y),screenHeight / 18);
                                        sprintf(extra, "%0.0f m", response.Players[i].Distance);
                                        esp.DrawText(Color(180, 250, 181, 200), extra,Vec2(screenWidth / 80, y), textsize);
                                    }
                                } else if (y < -screenHeight / 10 || y > screenHeight + screenHeight / 10) {
                                    if (x > screenWidth - screenWidth / 12)
                                        x = screenWidth - screenWidth / 120;
                                    else if (x < screenWidth / 120)
                                        x = screenWidth / 12;
                                    if (y > screenHeight / 2.5) {
                                        esp.DrawFilledCircle(Color(255, 0, 0, 80), Vec2(screenWidth, y),screenHeight / 18);
                                        sprintf(extra, "%0.0f m", response.Players[i].Distance);
                                        esp.DrawText(Color(180, 250, 181, 200), extra,Vec2(screenWidth - screenWidth / 80, y), textsize);
                                    } else {
                                        esp.DrawFilledCircle(Color(255, 0, 0, 80), Vec2(0, y),screenHeight / 18);
                                        sprintf(extra, "%0.0f m", response.Players[i].Distance);
                                        esp.DrawText(Color(180, 250, 181, 200), extra,Vec2(screenWidth / 80, y), textsize);
                                    }
                                }

                                if (isOutsideSafeZone(location, screen)) {
                                    Vec2 hintDotRenderPos = pushToScreenBorder(location, screen,(mScaleY * 100) / 2,5.0f);
                                    float angle = getDisplayAngle(hintDotRenderPos, screen);
                                    if (response.Players[i].isBot) {
                                        esp.DrawTriangle(Color::Green(255), hintDotRenderPos,(mScaleY * 20), angle);
                                    } else {
                                        esp.DrawTriangle(Color::Red(255), hintDotRenderPos,(mScaleY * 20), angle);
                                    }
                                }
                            }
                        } //Player.HeadLocation.z
                    } //response.PlayerCount
                    
                    for (int i = 0; i < response.GrenadeCount; i++) {
                        GrenadeData grenade = response.Grenade[i];
                        if (!isGrenadeWarning || grenade.Location.z == 1.0f) continue;
                        const char *grenadeTypeText;
                        switch (grenade.type) {
                            case 1: grenadeColor = Color::Red(255); grenadeTypeText = "Grenade"; break;
                            case 2: grenadeColor = Color::Orange(255); grenadeTypeText = "Molotov"; break;
                            case 3: grenadeColor = Color::Yellow(255); grenadeTypeText = "Stun"; break;
                            default: grenadeColor = Color::White(255); grenadeTypeText = "Smoke";
                       }
                       sprintf(extra, "%s (%0.0f m)", grenadeTypeText, grenade.Distance);
                       sprintf(text, "Throwable %s (%0.0f m)", grenadeTypeText, grenade.Distance);
                       esp.DrawText(grenadeColor, extra, Vec2(grenade.Location.x, grenade.Location.y + (screenHeight / 50)), textsize);
                       esp.DrawTexture(Color::White(255), text, Vec2(screenWidth / 2 + screenHeight / 245, screenHeight / 5.0), screenHeight / 45);
                       esp.DrawText(grenadeColor, "O", Vec2(grenade.Location.x, grenade.Location.y), textsize);
                    } //response.GrenadeCount
                    
                    for (int i = 0; i < response.VehicleCount; i++) {
                                if (isVehicles) {
                                    VehicleData vehicle = response.Vehicles[i];
                                    if (vehicle.Location.z != 1.0f) {
                                        esp.DrawVehicles(vehicle.VehicleName, vehicle.Distance, vehicle.Health, vehicle.Fuel, Vec2(vehicle.Location.x, vehicle.Location.y), screenHeight / 47);
                                    }
                                }
                    } //response.VehicleCount

                    for (int i = 0; i < response.ItemsCount; i++) {
                        // Items removed as requested
                    } //response.ItemsCount

                } //response.Success
                
                // ======================== PILL-STYLE ENEMY COUNTER ========================
                // Draw the pill counter: [ X Real ] [ X Bot ] - exactly like the image
                DrawPillCounter(esp, screenWidth, screenHeight, playerCount, botCount);

                if (options.tracingStatus) {
                    float py = screenHeight / 2;
                    float px = screenWidth / 2;
                    esp.DrawFilledRect(Color::Green(50),Vec2(options.touchY - options.touchSize / 2,py * 2 - options.touchX + options.touchSize / 2),Vec2(options.touchY + options.touchSize / 2,py * 2 - options.touchX - options.touchSize / 2));
                }

                // Aim range circle - shown when aimbot or bullet track is active
                if (options.openState == 0 || options.aimBullet == 0 || options.aimT == 0) {
                    float visualRange = options.aimingRange > 150 ? 150 * 2.5f : options.aimingRange * 2.5f;
                    esp.DrawCircle(Color::Green(100), Vec2(screenWidth / 2, screenHeight / 2), visualRange, 1.5f);
                }

                if (isLootItems) {
                    for (int i = 0; i < response.BoxItemsCount; i++) {
                        if (response.BoxItems[i].Location.z != 1.0f) {
                            BoxItemData *boxData = &response.BoxItems[i];
                            char *itemname;
                            int BoxCount = 0;
                            for (int ij = 0; ij < boxData->itemCount; ij++) {
                                if (GetBox((int) boxData->itemID[ij], &itemname)) {
                                    BoxCount++;
                                    esp.DrawDeadBoxItems(Color(), itemname,Vec2(boxData->Location.x,boxData->Location.y -(float) BoxCount *(screenHeight / 50)),textsize);
                                }
                            }
                        }
                    }
                }
            } //g_Token == g_Auth
        } //g_Auth
    } //g_Token
} //OnDraw

#endif //ESP_HACKS_H
