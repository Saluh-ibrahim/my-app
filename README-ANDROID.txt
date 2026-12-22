فتت لعبت - ملفات مصدر أندرويد

هذه ملفات مصدر Android أصلية باستخدام Kotlin و Jetpack Compose، وليست APK جاهزاً.

الملفات مسطحة كما طُلب، لذلك يجب وضع كل ملف في مكانه الصحيح داخل مشروع Android Studio:
- settings.gradle.kts و build.gradle.kts و gradle.properties في جذر المشروع.
- app-build.gradle.kts يجب إعادة تسميته إلى build.gradle.kts ووضعه داخل مجلد app.
- AndroidManifest.xml داخل app/src/main.
- MainActivity.kt داخل app/src/main/java/com/fatatla3bet/app.

المتطلبات:
- Android Studio حديث.
- JDK 17.
- Android SDK 35.
- Gradle يتم توليده/إدارته عبر Android Studio.

بعد ترتيب الملفات ومزامنة Gradle:
Build > Build Bundle(s) / APK(s) > Build APK(s)

مهم:
هذه نسخة أولية لتسجيل مجموع النقاط العام لكل جولة مع حفظ محلي. ليست بعد محرك قواعد تفصيلياً لكل لعبة؛ لا تعتبر احتساب النقاط قانونياً تلقائياً في البلوت أو التركس أو بقية الألعاب قبل إضافة قواعد كل لعبة والتحقق منها.
