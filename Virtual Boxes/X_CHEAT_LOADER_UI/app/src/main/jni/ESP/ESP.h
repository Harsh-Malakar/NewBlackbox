#ifndef ESP_ESP_H
#define ESP_ESP_H
#include "struct.h"

class ESP {
private:
    JNIEnv *_env;
    jobject _cvsView;
    jobject _cvs;
    jclass canvasView;
    jmethodID drawline;
    jmethodID drawrect;
    jmethodID drawfilledrect;
    jmethodID drawfilledrect2;
    jmethodID drawcurverect;


public:
    ESP() {
        _env = nullptr;
        _cvsView = nullptr;
        _cvs = nullptr;
        canvasView = nullptr;
        drawline = nullptr;
        drawrect = nullptr;
        drawfilledrect= nullptr;
        drawfilledrect2= nullptr;
        drawcurverect = nullptr;
    }

    ESP(JNIEnv *env, jobject cvsView, jobject cvs) {
        this->_env = env;
        this->_cvsView = cvsView;
        this->_cvs = cvs;
        canvasView = _env->GetObjectClass(_cvsView);
        drawline = _env->GetMethodID(canvasView, "DrawLine","(Landroid/graphics/Canvas;IIIIFFFFF)V");
        drawrect = _env->GetMethodID(canvasView, "DrawRect","(Landroid/graphics/Canvas;IIIIFFFFF)V");
        drawcurverect = _env->GetMethodID(canvasView, "DrawCurveRect","(Landroid/graphics/Canvas;IIIIFFFFF)V");
        drawfilledrect= _env->GetMethodID(canvasView, "DrawFilledRect","(Landroid/graphics/Canvas;IIIIFFFF)V");
        drawfilledrect2= _env->GetMethodID(canvasView, "DrawFilledRect2","(Landroid/graphics/Canvas;IIIIFFFF)V");
    }

    bool isValid() const {
        return (_env != nullptr && _cvsView != nullptr && _cvs != nullptr);
    }

    int getWidth() const {
        if (isValid()) {
            jclass canvas = _env->GetObjectClass(_cvs);
            jmethodID width = _env->GetMethodID(canvas, "getWidth", "()I");
            _env->DeleteLocalRef(canvas);
            return _env->CallIntMethod(_cvs, width);

        }
        return 0;
    }

    int getHeight() const {
        if (isValid()) {
            jclass canvas = _env->GetObjectClass(_cvs);
            jmethodID width = _env->GetMethodID(canvas, "getHeight", "()I");
            _env->DeleteLocalRef(canvas);
            return _env->CallIntMethod(_cvs, width);
        }
        return 0;
    }

    void DrawLine(Color color, float thickness, Vec2 start, Vec2 end) {
        if (isValid()) {
            _env->CallVoidMethod(_cvsView, drawline, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,thickness,start.x, start.y, end.x, end.y);
        }
    }

    void DrawRect(Color color, float thickness, Vec2 start, Vec2 end) {
        if (isValid()) {
            _env->CallVoidMethod(_cvsView, drawrect, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,thickness,start.x, start.y, end.x, end.y);
        }
    }

    void DrawCurveRect(Color color, float thickness, Vec2 start, Vec2 end) {
        if (isValid()) {
            _env->CallVoidMethod(_cvsView, drawcurverect, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,thickness,start.x, start.y, end.x, end.y);
        }
    }


    void DrawFilledRect2(Color color, Vec2 start, Vec2 end) {
        if (isValid()) {
            _env->CallVoidMethod(_cvsView, drawfilledrect, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,start.x, start.y, end.x, end.y);
        }
    }

    void DrawFilledRect(Color color, Vec2 start, Vec2 end) {
        if (isValid()) {
            _env->CallVoidMethod(_cvsView, drawfilledrect, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,start.x, start.y, end.x, end.y);
        }
    }

    void DrawFilledRoundRect(Color color, Vec2 start, Vec2 end) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawfilledroundrect= _env->GetMethodID(canvasView, "DrawFilledRoundRect","(Landroid/graphics/Canvas;IIIIFFFF)V");
            _env->CallVoidMethod(_cvsView, drawfilledroundrect, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,start.x, start.y, end.x, end.y);
        }
    }

    void DrawTransRoundRect(Color color, Vec2 start, Vec2 end) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawfilledroundrect= _env->GetMethodID(canvasView, "DrawTransRoundRect","(Landroid/graphics/Canvas;IIIIFFFF)V");
            _env->CallVoidMethod(_cvsView, drawfilledroundrect, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,start.x, start.y, end.x, end.y);
        }
    }

    void DrawFillCircle(Color color, Vec2 pos, float radius,float thickness) {
        if (isValid()) {
            jmethodID drawfilledcircle = _env->GetMethodID(canvasView, "DrawFillCircle","(Landroid/graphics/Canvas;IIIIFFFF)V");
            _env->CallVoidMethod(_cvsView, drawfilledcircle, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b, pos.x, pos.y, radius,thickness);
        }
    }

    void DrawTransCircle(Color color, Vec2 start, Vec2 end , float radius,float thickness) {
        if (isValid()) {
            jmethodID drawfilledcircle = _env->GetMethodID(canvasView, "DrawFillCircle","(Landroid/graphics/Canvas;IIIIFFFF)V");
            _env->CallVoidMethod(_cvsView, drawfilledcircle, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b, start.x, start.y, end.x, end.y, radius,thickness);
        }
    }

    void DrawTranslucentRoundRect(Color color, Vec2 start, Vec2 end , float radius,float thickness) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawfilledcircle = _env->GetMethodID(canvasView, "DrawFillCircle","(Landroid/graphics/Canvas;IIIIFFFF)V");
            _env->CallVoidMethod(_cvsView, drawfilledcircle, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,start.x, start.y, end.x, end.y,  radius,thickness);
        }
    }

    void DrawCircle(Color color, Vec2 pos, float radius,float thickness) {
        if (isValid()) {
            jmethodID drawcircle = _env->GetMethodID(canvasView, "DrawCircle","(Landroid/graphics/Canvas;IIIIFFFF)V");
            _env->CallVoidMethod(_cvsView, drawcircle, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b, pos.x, pos.y, radius,thickness);
        }
    }
    
    void DrawFilledTriangle(Color color, Vec2 pos, float size) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawFilledTriangle = _env->GetMethodID(canvasView, "DrawFilledTriangle","(Landroid/graphics/Canvas;IIIIFFF)V");
            _env->CallVoidMethod(_cvsView, drawFilledTriangle, _cvs, color.a, color.r,color.g, color.b, pos.x, pos.y, size);
        }
    }

    void DrawFilledCircle(Color color, Vec2 pos, float radius) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawfilledcircle = _env->GetMethodID(canvasView, "DrawFilledCircle","(Landroid/graphics/Canvas;IIIIFFF)V");
            _env->CallVoidMethod(_cvsView, drawfilledcircle, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b, pos.x, pos.y, radius);
        }
    }
    
   void DrawEnemyCount(Color color, Vec2 start, Vec2 end) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawline = _env->GetMethodID(canvasView, "DrawEnemyCount","(Landroid/graphics/Canvas;IIIIIIII)V");
            _env->CallVoidMethod(_cvsView, drawline, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b, (int) start.x, (int) start.y, (int) end.x, (int) end.y);
        }
    }

    void DrawName(Color color, const char *txt, Vec2 pos, float size) {
        if (isValid()) {
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawName","(Landroid/graphics/Canvas;IIIILjava/lang/String;FFF)V");
            jstring s = _env->NewStringUTF(txt);
            _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int)color.a, (int)color.r,(int)color.g, (int)color.b,s, pos.x, pos.y, size);
            _env->DeleteLocalRef(s);
        }
    }
    
    void DrawText(Color color, const char *txt, Vec2 pos, float size) {
        if (isValid()) {
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawText","(Landroid/graphics/Canvas;IIIILjava/lang/String;FFF)V");
            jstring s=_env->NewStringUTF(txt);
            _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,s, pos.x, pos.y, size);
            _env->DeleteLocalRef(s);
        }
    }
    
    void DrawTriangle(Color color, Vec2 center, float size, float angle) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawTriangle = _env->GetMethodID(canvasView, "DrawTriangle","(Landroid/graphics/Canvas;IIIIFFFF)V");
            // Equilateral Triangle, tip always outward
            float halfSize = size / 2;
            float tipSize = size * 0.8f;
            float tipX = center.x + (cos(angle * M_PI / 180.0f) * tipSize);
            float tipY = center.y + (sin(angle * M_PI / 180.0f) * tipSize);
            float leftX = center.x + (cos((angle + 120) * M_PI / 180.0f) * halfSize);
            float leftY = center.y + (sin((angle + 120) * M_PI / 180.0f) * halfSize);
            float rightX = center.x + (cos((angle - 120) * M_PI / 180.0f) * halfSize);
            float rightY = center.y + (sin((angle - 120) * M_PI / 180.0f) * halfSize);
            _env->CallVoidMethod(_cvsView, drawTriangle, _cvs, (int)color.a, (int)color.r,(int)color.g, (int)color.b, tipX, tipY, size, angle);
        }
    }
    
    void DrawTriangleFilled(Color color, Vec2 point1, Vec2 point2, Vec2 point3) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawTriangleFilled = _env->GetMethodID(canvasView, "DrawTriangleFilled","(Landroid/graphics/Canvas;IIIIFFFFFF)V");
            _env->CallVoidMethod(_cvsView, drawTriangleFilled, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,point1.x, point1.y,point2.x, point2.y,point3.x, point3.y);
        }
    }
    
    void DrawTexture(Color color, const char *txt, Vec2 pos, float size) {
        if (isValid()) {
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawTexture","(Landroid/graphics/Canvas;IIIILjava/lang/String;FFF)V");
            jstring s=_env->NewStringUTF(txt);
            _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,s, pos.x, pos.y, size);
            _env->DeleteLocalRef(s);
        }
    }
    
    void DrawItems(const char *txt, float distance, Vec2 pos, float size) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawItems","(Landroid/graphics/Canvas;Ljava/lang/String;FFFF)V");
            jstring s=_env->NewStringUTF(txt);
            _env->CallVoidMethod(_cvsView, drawtext, _cvs,s,distance, pos.x, pos.y, size);
            _env->DeleteLocalRef(s);
        }
    }
    
    void DrawDeadBoxItems(Color color, const char *txt, Vec2 pos, float size) {
        if (isValid()) {
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawDeadBoxItems","(Landroid/graphics/Canvas;IIIILjava/lang/String;FFF)V");
            jstring s=_env->NewStringUTF(txt);
            _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,s, pos.x, pos.y, size);
            _env->DeleteLocalRef(s);
        }
    }
    
    void DrawVehicles(const char *txt, float distance, float health, float fuel, Vec2 pos, float size) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawVehicles","(Landroid/graphics/Canvas;Ljava/lang/String;FFFFFF)V");
            jstring s = _env->NewStringUTF(txt);
            _env->CallVoidMethod(_cvsView, drawtext, _cvs,s, distance, health, fuel, pos.x, pos.y, size);
            _env->DeleteLocalRef(s);
        }
    }
    
    void DrawFilledName(Color color, Vec2 start, Vec2 end) {
        if (isValid()) {
            _env->CallVoidMethod(_cvsView, drawfilledrect, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,start.x, start.y, end.x, end.y);
        }
    }
    
    void DrawFilledRect1(Color color, Vec2 start, Vec2 end) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawline = _env->GetMethodID(canvasView, "DrawFilledRect1","(Landroid/graphics/Canvas;IIIIFFFF)V");
            _env->CallVoidMethod(_cvsView, drawline, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,start.x, start.y, end.x, end.y);
        }
    }
    
    void DrawTeamID(Color color,int teamid, Vec2 pos, float size) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawTeamID","(Landroid/graphics/Canvas;IIIIIFFF)V");
            _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,teamid, pos.x, pos.y, size);
        }
    }
    
    void DrawNation(Color color, const char *txt, Vec2 pos, float size) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            // Java signature: DrawNation(Canvas, int a, int r, int g, int b, String nametxt, int flag, float posX, float posY, float size)
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawNation","(Landroid/graphics/Canvas;IIIILjava/lang/String;IFFF)V");
            jstring s=_env->NewStringUTF(txt);
            // Pass flag=0 as the extra int parameter between String and float args
            _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b, s, (jint)0, pos.x, pos.y, size);
            _env->DeleteLocalRef(s);
        }
    }
    
    void DrawUserID(Color color, const char *txt, Vec2 pos, float size) {
        if (isValid()) {
           jclass canvasView = _env->GetObjectClass(_cvsView);
           jmethodID drawtext = _env->GetMethodID(canvasView, "DrawUserID","(Landroid/graphics/Canvas;IIIILjava/lang/String;FFF)V");
           jstring s=_env->NewStringUTF(txt);
           _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b, s, pos.x, pos.y, size);
           _env->DeleteLocalRef(s);
        }
    }
    
    void DrawTextName(Color color, const char *txt, Vec2 pos, float size) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawTextName","(Landroid/graphics/Canvas;IIIILjava/lang/String;FFF)V");
            jstring s=_env->NewStringUTF(txt);
            _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,s, pos.x, pos.y, size);
            _env->DeleteLocalRef(s);
        }
    }
    
    void DrawWeapon(Color color, int wid,int ammo, int ammo2, Vec2 pos, float size) {
        if (isValid()) {
            jclass canvasView = _env->GetObjectClass(_cvsView);
            jmethodID drawtext = _env->GetMethodID(canvasView, "DrawWeapon","(Landroid/graphics/Canvas;IIIIIIIFFF)V");
            _env->CallVoidMethod(_cvsView, drawtext, _cvs, (int) color.a, (int) color.r,(int) color.g, (int) color.b,wid,ammo,ammo2, pos.x, pos.y, size);
        }
    }

};


#endif //ESP_ESP_H
