# SplitLedger — Gizlilik Politikası

**Son Güncelleme:** 2026-12-02 · **Paket Kimliği:** `io.appfactory.splitledger`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Yerel Öncelikli Defter Depolama
Harcama gruplarınız, üye bakiyeleriniz, ödeme geçmişiniz, aylık kategori bütçeleriniz ve özel döviz kuru ayarlarınız cihaz veritabanınızda **%100 yerel olarak** saklanır. SplitLedger, zorunlu kayıt veya hesap oluşturma olmadan anında çalışır.

## 2. Cihaz İçi Fiş Tarama (`Kamera`, `Galeri`, `PDF`)
SplitLedger ile çektiğiniz veya paylaştığınız fiş görselleri ve PDF'ler; kalemleri, vergileri, servis ücretlerini ve bahşişleri ayıklamak için **%100 cihazınızda** işlenir. Fiş fotoğrafları OCR işlemi için telefonunuzdan asla dışarı çıkmaz ve geçici paylaşılan içe/dışa aktarma önbellek dosyaları **Ayarlar** bölümünden her zaman temizlenebilir.

## 3. Sıfır Reklam ve Sıfır İzleyici
SplitLedger, her iki sürümde de **hiçbir reklam SDK'sı**, **davranışsal analiz** veya **üçüncü taraf izleme kütüphanesi** içermez.

## 4. Açık Kaynak Çevrimdışı Modu (`foss` Sürümü)
Açık kaynaklı `foss` derlemesi (F-Droid, IzzyOnDroid ve GitHub Releases üzerinden dağıtılır) **sıfır `INTERNET` izni** beyan eder. Tüm defterler, fiş ekleri ve JSON/CSV yedekleri yalnızca yerel cihaz depolamasında kalır.

## 5. İsteğe Bağlı Bulut Yedekleme ve Hesap Silme (`play` Sürümü)
Hesapla giriş yapmak tamamen isteğe bağlıdır. Google Play sürümünde Google veya E-posta/Parola ile giriş yapmayı seçerseniz SplitLedger, yalnızca hesabınız için ayrılmış Firebase kiracınızda (`split-ledger-ewli6`) ve Firestore veritabanınızda (`split-ledger`) izole edilmiş bir JSON yedek anlık görüntüsü saklar. **Ayarlar** üzerinden istediğiniz zaman tek dokunuşla çıkış yapabilir veya bulut hesabınızı ve yedeğinizi kalıcı olarak silebilirsiniz (yerel çevrimdışı defteriniz bozulmadan kalır).

## 6. Veri Taşınabilirliği ve Bilgilendirme Notu
Kayıtlarınız üzerindeki tam kontrol her zaman sizdedir:
- Tam JSON yedeklerini veya CSV/PDF harcama raporlarını doğrudan **Ayarlar** veya **Bütçeler & Kasa** üzerinden dışa aktarın.
- İstediğiniz zaman taşınabilir JSON yedeklerinden geri yükleme yapın.
- Çevrimdışı döviz kurları, seyahat başına yerel olarak geçersiz kılabileceğiniz yerleşik tahminlerdir; dışa aktarılan PDF ve CSV paketleri düzenleyici kayıtlardır ve resmi vergi danışmanlığı değildir. Ödemeleri kapatmadan önce taranmış fiş toplamlarını daima kontrol edin.
