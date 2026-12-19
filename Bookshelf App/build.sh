set -e
[ -f android.jar ] || curl -sL -o android.jar https://raw.githubusercontent.com/Sable/android-platforms/master/android-33/android.jar
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass bookshelf -keypass bookshelf -alias k -keyalg RSA -validity 10000 -dname CN=Bookshelf
rm -rf cls && mkdir cls
javac -nowarn -source 8 -target 8 -bootclasspath android.jar -d cls Main.java Chrome.java Badge.java Sky.java
dalvik-exchange --dex --min-sdk-version=30 --output=classes.dex cls
aapt2 compile --dir res -o res.zip
aapt2 link -o u.apk res.zip -A assets -I android.jar --manifest AndroidManifest.xml --min-sdk-version 30 --target-sdk-version 34
zip -qj u.apk classes.dex
zipalign -f 4 u.apk a.apk
apksigner sign --ks key.jks --ks-pass pass:bookshelf --out Bookshelf.apk a.apk
apksigner verify Bookshelf.apk
