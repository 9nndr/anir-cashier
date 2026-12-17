# أنير كاشير (Anir Cashier) — source

تطبيق كاشير أندرويد بواجهة عربية، مستوحى من شاشات مكنة Verifone X990 لكنه تطبيق موبايل عادي.
الدفع بالبطاقة داخل التطبيق محاكاة للعرض فقط: لا قراءة كروت، ولا سحب أموال، ولا إدخال بيانات كارت.

## البناء
```
export ANDROID_SDK_ROOT=/path/to/android-sdk   # platform 33 + build-tools 33.0.2
export JAVA_HOME=/path/to/jdk-17
gradle assembleRelease
```
- compileSdk 33، minSdk 24، targetSdk 33
- لا يوجد أي اعتماد خارجي (AndroidX غير مستخدم في التطبيق نفسه؛ Robolectric للاختبارات فقط)
- التوقيع: `anir-cashier.jks` (alias `anircashier`) — الملف وكلمة السر منفصلين عن هذا الأرشيف، لازم يتحفظوا عشان التحديثات تركب فوق بعضها.

## الاختبارات
`gradle testReleaseUnitTest` — ٦ اختبارات Robolectric تغطي: الدخول بالرقم، بيع نقدي كامل، بيع بالبطاقة (تجريبي)، إرجاع واسترجاع المخزون، وردية وتقرير Z، وشاشات التقارير.

## الملفات
- `Db.java` قاعدة البيانات (SQLite) والاستعلامات
- `SellScreen/CartScreen/PayScreen/ReceiptScreen` دورة البيع
- `ProductsScreen/InvoicesScreen/ReportsScreen/ShiftScreen/SettingsScreen` باقي الشاشات
- `Printer.java` طباعة ESC/POS على طابعة بلوتوث (CP864 للعربية)
- مسح الباركود بالكاميرا عبر zxing-android-embedded (الاعتماد الخارجي الوحيد)
- نسخة احتياطية: حفظ ملف قاعدة البيانات من الإعدادات، والاسترجاع باختيار نفس الملف

## قاعدة مهمة
مبيعات «البطاقة (تجريبي)» لا تغيّر المخزون ولا تدخل في إجمالي الفلوس ولا في المتوقع في الدرج؛ بتظهر في التقارير كسطر منفصل فقط.
