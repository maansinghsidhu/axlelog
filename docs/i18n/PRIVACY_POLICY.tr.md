# AxleLog — Gizlilik Politikası

**Son Güncelleme:** 2026-12-03 · **Paket Kimliği:** `io.appfactory.axlelog`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Önce Cihaz İçi Depolama ve Tanılama
Araçlarınız, yakıt dolumlarınız, bakım kayıtlarınız, aralık kurallarınız ve kilometre okumalarınız cihazınızda AxleLog'un yerel Room/SQLite veritabanı içinde gizli olarak saklanır. ISO-3779 VIN çözümleme, uyarı ışığı arama, OBD-II kodu arama ve cihaz içi kilometre/pompa OCR işlemleri **%100 yerel olarak** çalışır — kamera kareleri ve VIN numaraları asla telefonunuzdan çıkmaz.

## 2. Sıfır Reklam ve Sıfır İzleyici
AxleLog **hiçbir reklam SDK'sı**, **hiçbir davranışsal analiz** ve **hiçbir üçüncü taraf izleme kütüphanesi** içermez.

## 3. Açık Kaynak Çevrimdışı Mod (`foss` Derlemesi)
Açık kaynaklı `foss` derlemesi (F-Droid, IzzyOnDroid ve GitHub Releases üzerinden dağıtılır) **sıfır `INTERNET` izni** beyan eder ve tüm Google Play Services ile Firebase SDK'larını kaldırır. Siz manuel olarak bir CSV, JSON veya PDF dosyası dışa aktarmadıkça garaj verileriniz yalnızca cihazınızda kalır.

## 4. İsteğe Bağlı Bulut Yedeği (`play` Derlemesi)
Hesaba giriş yapmak tamamen isteğe bağlıdır. Google Play sürümünde Google veya E-posta ile giriş yapmayı seçerseniz, yalnızca araç özetleriniz, yakıt kayıtlarınız ve bakım kayıtlarınız yalıtılmış AxleLog bulut çalışma alanınıza (Auth kiracısı `axlelog-ywrox`, Firestore veritabanı `axlelog`) eşitlenir. **VIN numaraları asla yüklenmez.** **Garaj ve Ayarlar** bölümünden dilediğiniz zaman tek dokunuşla çıkış yapabilir veya bulut hesabınızı ve eşitlenmiş yedeklerinizi kalıcı olarak silebilirsiniz.

Ayrıca [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#axlelog) belgesini inceleyebilir veya [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#axlelog) üzerinden çevrimiçi olarak hesap ve bulut verisi silme talebinde bulunabilirsiniz.

## 5. Yerel Depolama Kontrolü ve Veri Taşınabilirliği
Verilerinizin tam mülkiyetini her zaman elinizde tutarsınız:
- Doğrudan **Garaj ve Ayarlar** üzerinden Fuelio, Car Report ve LubeLogger CSV'lerini veya tam JSON yedeklerini içe ve dışa aktarın.
- Geçici PDF dışa aktarımlarını ve kamera yakalama önbelleğini tek dokunuşla temizleyin.
- Bulut hesabınızı ve eşitlenmiş verilerinizi doğrudan uygulama içinden kalıcı olarak silin.

## 6. Bilgilendirme ve Sürüş Güvenliği Uyarısı
AxleLog'un uyarı ışığı açıklamaları, OBD-II P-kodları, VIN çözümleme ve bakım geri sayımları yalnızca bilgilendirme amaçlıdır — sertifikalı mekanik tanılamanın yerini **almaz**. Sürüş sırasında asla AxleLog kullanmayın.
