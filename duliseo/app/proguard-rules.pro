# 위젯 체크 동작은 클래스 이름으로 찾아 실행된다.
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
