# AETHERMOOR — Oyun Tasarım Dokümanı (GDD) v1.0

> **Çalışma adı:** Aethermoor (istediğin zaman değiştir)
> **Tür:** Mobil, ücretsiz, açık dünya MMORPG (World of Prandis tarzı)
> **Platform:** Android (Google Play), sonra iOS
> **Bu doküman neyi kapsar:** Oyunun tüm sistemleri, formüller, veri yapıları, teknik mimari, yol haritası ve AI Studio'ya verilecek komut şablonları.

---

## 0. ÖNEMLİ NOTLAR (önce bunu oku)

### 0.1 "Aynısını yapmak" ne demek, ne demek değil
- **Serbest olan:** Oyun türü, sistem fikirleri (manuel savaş, uçan binek, pet, raid, arena, lonca, açık müzayede vb.). Mekanikler telif konusu değildir.
- **Serbest olmayan:** Orijinal oyunun adı, karakter/ırk/bölge isimleri, hikâyesi, görselleri, modelleri, müzikleri, ikonları, arayüz tasarımı ve kodu. Bunları kopyalarsan Google Play'den kaldırılma ve hukuki sorun riski vardır.
- **Bu yüzden bu dokümanda:** Referans oyunun sistemleri örnek alındı, ama **isimler, dünya, hikâye ve tüm sayılar özgündür.** Görselleri ve sesleri kendin üret, lisanslı paket al veya AI ile özgün üret.

### 0.2 Dürüst kapsam uyarısı
World of Prandis gibi bir oyun bir stüdyonun yıllarca ve sunucu altyapısıyla yaptığı iştir. Tek kişi + AI ile bunu bitirmek mümkündür **ama** şu kurallarla:
1. Tek komutla tüm oyun yazdırılamaz. Modül modül, faz faz gidilir (Bölüm 20-21).
2. **Önce çevrimdışı tek oyunculu çekirdek** yapılır (savaş, eşya, görev, pet, binek). Sunucu/çok oyunculu kısım **sonra** eklenir.
3. İlk sürüm (MVP) küçük tutulur: 1 bölge, 3 sınıf, 1 zindan. Sonra genişletilir.

### 0.3 Doğrulanmış bilgi ile bizim tasarımımız ayrımı
- Bölüm 1 = referans oyun hakkında internetten doğrulanan bilgiler.
- Bölüm 2 ve sonrası = **bizim tasarımımız.** Sayılar başlangıç değeridir, oyun testiyle dengelenmelidir.
- Referans oyunun iç sayılarını (hasar formülleri, drop oranları) kamuya açık kaynaklarda bulamadım. Uydurup "orijinali böyle" demiyorum; hepsi bizim önerimizdir.

---

## 1. REFERANS OYUN: World of Prandis (doğrulanmış bilgiler)

| Konu | Bilgi |
|---|---|
| Geliştirici | Oryugen (Güney Koreli stüdyo), global için ilk oyunları |
| Açık beta | 24 Mayıs 2017 (Android) |
| Model | Ücretsiz + uygulama içi satın alma; pay-to-win VIP yolu yok diye tanıtılıyor |
| Görsel stil | 3D, chibi/anime tarzı |
| Dünya | Kesintisiz (seamless) açık dünya |
| Savaş | **Otomatik savaş yok**, manuel/gerçek zamanlı |
| Fraksiyonlar | İki savaşan taraf; erkek ve kadın karakter tarafları (Vir / Femina). Rakip kamplar ve serbest saha savaşları var |
| Irk / sınıf | 3 ırk, başlangıçta 6 sınıf. Sonraki sürümlerde Şaman gibi yeni sınıf eklenmiş; kaynaklar 6-8 arası sayı veriyor (sürüme göre değişiyor) |
| Sınıf örnekleri | Savaşçı, Paladin, Avcı, Suikastçı, Büyücü, Warlock, Rahip (+Şaman) |
| Hareket | Uçan binekler, dünyada uçarak gezme |
| Pet / Binek | İki ayrı sistem. Pet bonusu **her zaman** aktif, binek bonusu **sadece bindiğinde** aktif. Başlangıçta tarafa göre ücretsiz pet/binek verilir |
| Pet işlevi örneği | Savaş dışındayken can yenilenmesi (Recovery) gibi bonuslar |
| Karakter | 2 sunucu, sunucu başına 3 karakter. Tüm karakterlerde "Block" (blok) statı var |
| PvE | Zindanlar, raid'ler (çok oyunculu instance'lar) |
| PvP | Gerçek zamanlı Arena, Colosseum, saha savaşları |
| Sosyal | Lonca, parti, 1'e 1 ticaret, **Müzayede (Auction House)** |
| Yaşam becerileri | Craft (üretim), balıkçılık |
| Dil | 20 dile kadar destek |
| Eleştiriler | Güçlü cihaz ister, kontroller bazen yavaş/tepkisiz hissettiriyor |

**Çıkarım (bizim için ders):** Başarı noktaları = manuel savaş + açık dünya + uçuş + pet/binek koleksiyonu + sosyal sistemler + adil monetizasyon. Zayıf noktası = kontrol gecikmesi ve ağır performans. **Biz kontrol hissine ve performansa ilk günden öncelik vereceğiz.**

---

## 2. VİZYON VE TASARIM SÜTUNLARI

**Tek cümle:** "Telefonda PC kalitesinde MMORPG hissi; otomatik savaş yok, cüzdanla değil beceriyle güçlenme."

**Sütunlar:**
1. **Manuel savaş:** Oyuncu hareket eder, kaçar, blok yapar, skill zamanlar. Auto-battle yok.
2. **Keşif ve uçuş:** Kesintisiz harita, uçan binek, gizli alanlar, hazine.
3. **Koleksiyon:** Pet, binek, kostüm, ünvan.
4. **Adil ekonomi:** Güç satılmaz. Gerçek parayla kozmetik ve kolaylık alınır.
5. **Birlikte oynama:** Parti, lonca, raid, fraksiyon savaşı.
6. **Performans:** 3 yıllık orta segment telefonda 30 FPS hedefi.

**Hedef kitle:** 15+ yaş, MMORPG sevenler, orta/üst segment Android cihaz sahipleri.
**Oturum uzunluğu:** 10-40 dakika. Günlük rutin 20-30 dakikada tamamlanabilmeli.

---

## 3. DÜNYA VE HİKÂYE (özgün)

### 3.1 Dünya: Velmora
Gökyüzünde asılı kristal adalar ve altındaki geniş kıtalardan oluşan bir dünya. Dünyanın enerjisi "Aether" denen bir kaynaktan gelir. Bin yıl önce Aether Çekirdeği ikiye bölünmüş, iki kıta ayrı güç kazanmıştır.

### 3.2 İki fraksiyon
| | **Güneş Birliği (Solari)** | **Ay Sözleşmesi (Lunari)** |
|---|---|---|
| Bölge | Solhaven Yaylaları | Lunareach Ormanları |
| Tema | Altın, çöl, antik şehirler | Gümüş, gece ormanı, bataklık |
| Başlangıç peti | Çöl Tilkisi benzeri (özgün: **Kum Fennek**) | Kurt benzeri (özgün: **Gölge Yavrusu**) |
| Başkent | Aurelis | Noctwyn |

> Referans oyunda taraflar cinsiyete bağlı. **Bizde tarafı oyuncu seçer, cinsiyetten bağımsızdır** (hem özgünlük hem kapsayıcılık için).

### 3.3 Ana hikâye iskeleti (5 perde)
1. **Uyanış:** Karakter, gökten düşen bir Aether parçasının yanında uyanır. Fraksiyonunun şehrine ulaşır.
2. **Savaşın gölgesi:** İki fraksiyon sınır kasabaları için savaşıyor. Karakter ilk sınır görevlerini yapar.
3. **Çatlak:** Aether Çekirdeğinin üçüncü bir parçası olduğu ortaya çıkar. İki taraf da onu istiyor.
4. **Gölge Konseyi:** Üçüncü güç ortaya çıkar. Fraksiyonlar geçici ittifak yapmak zorunda kalır (raid içeriği).
5. **Çekirdek:** Final raid. Sonrasında sezonluk genişleme paketleri.

### 3.4 Bölgeler (MVP + sonrası)
| # | Bölge | Seviye | Fraksiyon | Özellik |
|---|---|---|---|---|
| 1 | Solhaven Başlangıç Vadisi | 1-10 | Solari | Eğitim, ilk pet |
| 2 | Lunareach Başlangıç Ormanı | 1-10 | Lunari | Eğitim, ilk pet |
| 3 | Kristal Göller | 10-20 | Tarafsız | Balıkçılık, ilk zindan |
| 4 | Kızıl Kanyon | 20-30 | Tarafsız | Madencilik, saha savaşı |
| 5 | Uçan Adalar | 30-40 | Tarafsız | Uçuş zorunlu bölge |
| 6 | Donmuş Zirve | 40-50 | Tarafsız | Dünya boss'u |
| 7 | Aether Harabeleri | 50-60 | Tarafsız | Raid girişi |

---

## 4. KARAKTER OLUŞTURMA

### 4.1 Akış
1. Sunucu seç (başlangıçta 2 sunucu; sunucu başına **3 karakter slotu**).
2. Fraksiyon seç (Solari / Lunari). Sonradan değiştirilemez (ücretli fraksiyon transferi ileride).
3. Irk seç (3 ırk).
4. Sınıf seç.
5. Görünüm: yüz, saç, saç rengi, ten, vücut tipi, 8 yüz detayı, isim (3-12 karakter, küfür/kısıtlı kelime filtresi).
6. Giriş cutscene'i (atlanabilir).

### 4.2 Üç ırk (özgün)
| Irk | Teması | Pasif bonus (küçük, dengeli) |
|---|---|---|
| **Aldren** (insan) | Çok yönlü | +%3 XP kazancı |
| **Fenn** (hayvan kulaklı, çevik) | Hız | +%2 hareket hızı, +%2 kritik şansı |
| **Gorrim** (iri, dayanıklı) | Dayanıklılık | +%4 maks can, +%1 blok şansı |

Irk bonusları **çok küçük** tutulur; sınıf dengesini bozmasın.

### 4.3 Altı sınıf (özgün, referans türlerden ilham)
| Sınıf | Rol | Silah | Menzil | Özellik |
|---|---|---|---|---|
| **Vanguard** (Savaşçı) | Hasar/Tank karışık | Kılıç + kalkan veya çift el | Yakın | Öfke (Fury) barı |
| **Warden** (Koruyucu) | Tank | Tek el + büyük kalkan | Yakın | Yüksek blok, taunt |
| **Ranger** (Avcı) | Menzilli hasar | Yay | Uzak | Tuzaklar, pet hasar bonusu |
| **Shade** (Suikastçı) | Patlama hasar | Hançer çifti | Yakın | Gizlilik, arkadan vuruş bonusu |
| **Arcanist** (Büyücü) | Alan hasarı | Asa | Uzak | Element zinciri, düşük can |
| **Cleric** (Şifacı) | Destek | Tılsım/asa | Orta | İyileştirme, buff, diriltme |

**Sonradan eklenecek 7. sınıf:** Totemist (Şaman benzeri) — Faz 7 sonrası.

### 4.4 Sınıf kimlikleri (özet kaynak sistemleri)
- Vanguard: **Fury** (vurdukça dolar, 100 max, harcayarak güçlü skill)
- Warden: **Bastion** (blok yaptıkça dolar, takım koruma skill'i)
- Ranger: **Focus** (zamanla dolar, nişan skill'i)
- Shade: **Combo Noktası** (5'e kadar, bitirici skill)
- Arcanist: **Mana** + element yükü
- Cleric: **Mana** + ışık yükü

---

## 5. STAT SİSTEMİ

### 5.1 Ana statlar
| Stat | Kısaltma | Etkisi |
|---|---|---|
| Güç | STR | Fiziksel saldırı |
| Çeviklik | AGI | Kritik şansı, kaçınma, menzilli saldırı |
| Zeka | INT | Büyü saldırısı |
| Dayanıklılık | VIT | Maks can, savunma |
| Ruh | SPI | Mana, mana yenilenme, iyileştirme gücü |

Her seviyede otomatik stat artışı + sınıfa göre ağırlıklar (örn. Vanguard: STR 3, VIT 2, AGI 1). Elle stat dağıtımı **yok** (karmaşıklığı azaltmak için); build çeşitliliği eşya ve skill'lerle gelir.

### 5.2 Türetilmiş statlar (başlangıç formülleri)
```
MaxHP        = 120 + level*35 + VIT*10 + ekipman
MaxMP        = 60  + level*10 + SPI*6  + ekipman
FizikSaldırı = STR*2.0 + AGI*0.5 + silahHasarı
BüyüSaldırı  = INT*2.2 + SPI*0.3 + silahHasarı
Savunma      = zırhToplamı + VIT*0.8
BüyüDirenci  = büyüDirenciEkipman + SPI*0.5
KritikŞansı  = 5% + AGI*0.05%   (üst sınır %50)
KritikHasarı = +%50 temel (ekipmanla artar, üst sınır +%150)
Blok Şansı   = %5 (herkeste) + sınıf/ekipman bonusu (üst sınır %40)
Kaçınma      = %2 + AGI*0.03%   (üst sınır %30)
HareketHızı  = 5.0 m/sn temel (bineklerle artar)
```

### 5.3 Blok statı (referans oyundaki ortak stat gibi)
- Tüm sınıflarda vardır. Başarılı blok = gelen hasarı **%40 azaltır** ve ekranda "BLOCK" efekti gösterir.
- Warden sınıfı +%15 sınıf bonusu alır.
- Blok kritik hasarı da azaltır.

---

## 6. SAVAŞ SİSTEMİ (manuel, gerçek zamanlı)

### 6.1 Kontroller (mobil)
```
SOL ALT: Sanal joystick (hareket)
SAĞ ALT: Büyük "Temel Saldırı" butonu
         Etrafında 4-6 skill butonu (cooldown halkası ile)
         Takla/Kaçış (dodge) butonu
SAĞ ÜST: Hedef değiştir butonu, Binek butonu
ORTA ÜST: Hedef çerçevesi (isim, can, buff/debuff ikonları)
SOL ÜST: Oyuncu çerçevesi (can, mana/kaynak, level, XP)
SAĞ ÜST KÖŞE: Mini harita
```
- **Hedef kilidi:** Düşmana dokun = hedef. Temel saldırı otomatik hedefe döner, ama **vuruş için oyuncunun yaklaşıp tuşa basması gerekir** (auto-battle değil).
- **Giriş gecikmesi hedefi:** Dokunuştan animasyon başlangıcına **≤100 ms**. Referans oyunun şikâyeti olan "tepkisiz kontrol" bizde çözülmeli.
- **Input buffer:** Skill animasyonu sırasında basılan tuş 150 ms'ye kadar kuyruğa alınır.

### 6.2 Hasar formülü
```
Azaltma  = Savunma / (Savunma + 50*saldıranSeviye + 400)
Ham      = SaldırıGücü * SkillÇarpanı
Hasar    = Ham * (1 - Azaltma) * rastgele(0.95..1.05)
Kritik   = Hasar * (1.5 + kritikHasarBonusu)  [kritik şans tutarsa]
Blok     = Hasar * 0.60                        [blok şans tutarsa]
Kaçınma  = 0                                   [kaçınma tutarsa]
Öncelik: Kaçınma -> Blok -> Kritik (ayrı ayrı zar atılır, kaçınma tutarsa diğerleri iptal)
```

### 6.3 Skill yapısı
- Her sınıfın **temel saldırı zinciri** (3 vuruşluk kombo) + **6 aktif skill** + **2 pasif** + **1 ultimate** (level 40).
- Skill'ler: seviye 1-10 arası yükseltilir (Skill Point + altın).
- Aynı anda **en fazla 6 skill** slota konur (oyuncu seçer).
- Cooldown: 3 sn - 60 sn. Ultimate: 120 sn.
- Global cooldown (GCD): 0.5 sn (spam önleme).

**Örnek skill tablosu (Vanguard):**
| Skill | Tür | Maliyet | CD | Etki |
|---|---|---|---|---|
| Çapraz Kesik | Hasar | 0 | 3 sn | %120 fiziksel hasar, +10 Fury |
| Kalkan Çarpması | Kontrol | 15 Fury | 8 sn | %90 hasar, 1.5 sn sersemletme |
| Savaş Narası | Buff | 20 Fury | 25 sn | 10 sn +%15 saldırı (parti) |
| Girdap Kılıcı | Alan | 30 Fury | 10 sn | 5 m çapta %160 hasar |
| Atılış | Hareket | 0 | 12 sn | 8 m hamle, yolundaki düşmanı iter |
| Demir Duruş | Savunma | 25 Fury | 30 sn | 5 sn %50 hasar azaltma |
| **Kızıl Fırtına (Ult)** | Ultimate | 100 Fury | 120 sn | 6 sn dönen alan hasarı %400 toplam |

### 6.4 Durum etkileri (buff/debuff)
Sersemletme, yavaşlatma, zehir (DoT), yanma (DoT), kanama (DoT), korku, susturma, kök salma, kalkan, yenilenme, saldırı/savunma artışı/azalması.
- **Direnç kuralı:** Aynı kontrol (CC) art arda uygulanınca süresi %50 azalır (CC diminishing returns), 3. uygulamada 5 sn bağışıklık.
- **Max 20 buff + 20 debuff.**

### 6.5 Düşman AI
| Durum | Davranış |
|---|---|
| Idle | Spawn noktası etrafında gezinir |
| Aggro | Algılama yarıçapı (saldırgan canavar 12 m, pasif 0 m) |
| Chase | Hedefi kovalar; leash mesafesi 35 m |
| Attack | Menzile girince saldırır, skill rotasyonu |
| Leash/Reset | Çok uzaklaşırsa spawn'a döner, tam can yeniler |
| Elite | %2 şansla spawn, 3x can, ekstra drop |

- **Tehdit (aggro) tablosu:** Hasar + iyileştirme + taunt tehdidi toplanır; en yüksek tehditteki oyuncuyu hedefler.
- **Telegraph:** Güçlü saldırılardan önce zeminde kırmızı alan gösterilir (kaçma imkânı).

### 6.6 Ölüm
- Ölünce: yakın "Aether Sunağı"nda dirilme (ücretsiz) veya yerinde diril (diriltme tılsımı).
- Ekipman dayanıklılığı **%5** düşer. XP kaybı yok (mobil dostu).
- PvP ölümünde dayanıklılık kaybı yok.

---

## 7. SEVİYE VE İLERLEME

### 7.1 Seviye sınırı
- Lansman: **60**. Genişleme paketlerinde +10.

### 7.2 XP eğrisi
```
XP_sonraki(L) = round(100 * L^1.8)
```
Yaklaşık değerler: L1→100, L10→6.300, L20→22.000, L30→45.600, L40→76.500, L50→114.500, L59→154.000.

### 7.3 XP kaynakları
Canavar öldürme (seviye farkı çarpanı), görev (ana kaynak), zindan, günlük görevler, keşif (yeni bölge bulma), yaşam becerileri (küçük).
- **Seviye farkı:** Canavar oyuncudan 5+ seviye düşükse XP %10; 5+ yüksekse %130 (üst sınır).
- **Dinlenme XP'si:** Çevrimdışı geçen her saat dinlenme havuzuna 1.000 XP'lik pay ekler (günlük max 8 saat birikir); havuz doluyken kazanılan XP +%50 olur.

### 7.4 Seviye atlayınca
Skill Point (+1/seviye), yeni skill açılması, bölge/zindan kilidi, başarım (achievement).

### 7.5 Ünvan ve başarımlar
200+ başarım: keşif, savaş, koleksiyon, sosyal. Ünvanlar küçük stat bonusu verir (üst sınır toplam %3).

---

## 8. EŞYA SİSTEMİ

### 8.1 Ekipman slotları (10)
Silah, Yan El (kalkan/ek silah), Kask, Zırh, Eldiven, Çizme, Kolye, Yüzük ×2, Pelerin. + Kozmetik slotları (görünüm).

### 8.2 Nadirlik
| Nadirlik | Renk | Ek stat sayısı | Kaynak |
|---|---|---|---|
| Sıradan | Gri | 0 | Normal canavar |
| Yaygın | Yeşil | 1 | Görev, canavar |
| Nadir | Mavi | 2 | Zindan, elit |
| Epik | Mor | 3 | Raid, craft |
| Efsanevi | Turuncu | 4 + benzersiz efekt | Raid boss, büyük etkinlik |

### 8.3 Güçlendirme (Enhancement)
Eşya +0'dan +10'a yükseltilir. Her + temel statı **%10** artırır.

| Hedef | Başarı şansı | Başarısızlık sonucu |
|---|---|---|
| +1 → +3 | %100 | Yok |
| +4 | %80 | Yok |
| +5 | %65 | Yok |
| +6 | %50 | Yok |
| +7 | %38 | −1 seviye veya koruma tılsımı |
| +8 | %28 | −1 seviye veya koruma tılsımı |
| +9 | %20 | −1 seviye veya koruma tılsımı |
| +10 | %14 | −1 seviye veya koruma tılsımı |

- Maliyet: Güçlendirme taşı + altın (seviyeye göre artar).
- **Şans oranı arayüzde açıkça gösterilir** (Google Play şeffaflık beklentisi).
- **Pity (acıma) sistemi:** Art arda başarısızlıkta şans %+2, başarıda sıfırlanır.
- Koruma tılsımı **oyun içi çalışarak** da kazanılabilir; sadece parayla satılmaz.

### 8.4 Soket ve mücevher
Epik+ ekipmanlarda 1-3 soket. Mücevher çeşitleri: Saldırı, Savunma, Kritik, Can, Blok. Mücevher birleştirme: 3 aynı → 1 üst seviye.

### 8.5 Set bonusu
Aynı setten 2/4/6 parça = kademeli bonus. Örn. "Aurelis Muhafızı" 2: +5% savunma, 4: +8% can, 6: skill CD −%5.

### 8.6 Dayanıklılık
Ekipman %0'a düşerse stat vermez. Tamir: NPC (altın). Ölümde −%5.

### 8.7 Envanter
- Başlangıç 40 slot, 200'e kadar genişler (altınla; **elmasla sınırlı sayıda**).
- Depo (banka): 100 slot, hesap geneli paylaşımlı depo 50 slot.
- Yığınlanabilir malzemeler: 999.

### 8.8 Bağlama (Binding)
Bind-on-Pickup (BoP), Bind-on-Equip (BoE), Serbest. Müzayedede sadece serbest/BoE satılır.

---

## 9. PET VE BİNEK SİSTEMİ

> Referans oyunda **pet ve binek ayrı sistemlerdir.** Pet bonusu her zaman aktif; binek bonusu sadece bindiğinde. Biz de bu kuralı koruyoruz.

### 9.1 Pet
- **Aktif pet slotu:** Başta 1, level 30'da 2.
- **Bonus her zaman aktif** (savaşta, savaş dışında, her yerde).
- Pet'in kendisi savaşmaz (MVP'de); sadece **pasif bonus + otomatik loot toplama** verir. İleride Ranger'a özel savaşan pet.
- **Başlangıç peti:** Fraksiyona göre ücretsiz (Kum Fennek / Gölge Yavrusu).
- Nadirlik: Yaygın / Nadir / Epik / Efsanevi.
- **Bonus örnekleri:** Yenilenme (savaş dışında can yeniler), Altın Bonusu (+%3), XP bonusu (+%2), Loot yarıçapı, Savunma/Saldırı küçük artışları.
- **Kazanım:** Altınla NPC'den (pahalı), zindan düşüşü, etkinlik, yumurta çıkarma.
- **Pet seviyesi:** Pet yemi ile 1-20 arası, her seviye bonusu artırır. Evrim (3 aşama) kozmetik değişir.

### 9.2 Binek
- **Bonus sadece binekteyken** geçerli (esas bonus: hız).
- Türler: **Kara** (hız +%40...+%100), **Uçan** (level 20'de açılır).
- **Başlangıç bineği:** Level 5 görev zincirinden ücretsiz.
- Binek çağırma süresi 1.5 sn; savaşa girince veya hasar alınca otomatik iner.
- **Binek koleksiyonu:** 30+ binek lansmanda. Nadir olanlar raid ve etkinlikten.

### 9.3 Uçuş sistemi
- Uçuş sadece **açık dünya bölgelerinde** (zindan, arena, saha savaşı alanında kapalı).
- **Dayanıklılık (stamina) barı:** Uçarken azalır, yerde dolar. Binek seviyesine göre 30-90 sn sürekli uçuş.
- Kontroller: joystick = yön, **Yüksel / Alçal** butonları, **Hızlan** butonu.
- Uçan hedefler: Adalar arası seyahat, gizli sandıklar, uçan canavar boss'ları.
- Uçuşta savaş **yok** (sadece iniş sonrası), ama uçuş görevleri/halka geçme mini oyunu var.
- **Performans:** Uçuş yüksekliği 150 m ile sınırlı, uzak LOD (detay seviyesi) agresif.

---

## 10. GÖREV SİSTEMİ

### 10.1 Görev türleri
| Tür | Açıklama | Ödül ağırlığı |
|---|---|---|
| Ana hikâye | Hikâye ilerler, bölgeler açılır | XP + eşya + binek/pet |
| Yan görev | Bölge hikâyeleri | XP + altın |
| Günlük | Her gün sıfırlanır (max 10) | XP + malzeme + elmas (az) |
| Haftalık | Zindan/boss odaklı | Epik malzeme |
| Keşif | Haritada yeni nokta bul | Başarım + küçük XP |
| Toplama/Avlanma | X tane eşya / canavar | Altın + XP |
| Zincir | Çok adımlı hikâye | Büyük ödül |
| Fraksiyon | Savaş katkı görevleri | Fraksiyon puanı |

### 10.2 Görev akışı
1. NPC üstünde **! (sarı)** = yeni görev, **? (sarı)** = teslim.
2. Görev günlüğünde hedefler listelenir, **dokununca otomatik yürüme** (kara) veya otomatik uçuş rotası başlar.
3. **Not:** Otomatik yürüme olacak, ama **otomatik savaş yok.** Bu bilinçli bir tasarım kararıdır.
4. Görev hedefi türleri: Konuş, Öldür, Topla, Ulaş, Eşlik et, Savun (dalga), Kullan (eşya), Balık tut, Üret.
5. Diyalog sistemi: 1-3 seçenekli, sesli satır opsiyonel, atlanabilir.

### 10.3 Görev tasarım kuralları
- Her bölgede **40-60 görev** (MVP'de bölge başına 25).
- Görev yoğunluğu: bir seviye = ~8-12 dakika.
- Hiçbir görev hedefi 3 dakikadan fazla yürüme gerektirmemeli.
- Her 5 seviyede bir **zindan görevi** teşvik edilir.

---

## 11. YAŞAM BECERİLERİ

| Beceri | Mekanik | Çıktı |
|---|---|---|
| **Balıkçılık** | Suya yaklaş, olta at, zamanlama mini oyunu (çubuğu hizala) | Balık, nadir eşya, pet yemi |
| **Madencilik** | Cevher damarına vur (3 vuruş) | Cevher, mücevher |
| **Bitki toplama** | Bitkiye dokun, 2 sn toplama | Şifa bitkisi, iksir malzemesi |
| **Demircilik** | Reçete + malzeme + altın → ekipman | Silah, zırh |
| **Simya** | Reçete → iksir (can, mana, buff) | Tüketilebilir |
| **Terzilik** | Reçete → hafif zırh, çanta | Zırh, envanter genişletme |

- Her becerinin **1-100 seviyesi** vardır, kullandıkça artar.
- Üretimde başarısızlık yok (sadece kalite şansı: Normal %70, İyi %25, Mükemmel %5).
- Toplanabilir kaynaklar dünyada **yeniden doğar** (5 dk), oyuncular arasında kaynak rekabeti için **instanced değil, paylaşımlı**.

---

## 12. ZİNDAN VE RAID

### 12.1 Zindan (4 kişi)
- Instance (özel kopya) olarak açılır. **Parti şart değil** (matchmaking ile otomatik).
- Rol önerisi: 1 Tank, 1 Şifacı, 2 Hasar.
- Zorluk: Normal / Zor / Kabus.
- Günlük giriş sınırı: ilk 3 koşu tam ödül, sonrası %50.
- **MVP zindanı:** "Kristal Mağara" (level 10-15): 3 ara boss + 1 final boss, süre 15-20 dk.

### 12.2 Raid (8-16 kişi)
- Haftalık kilit (lockout). Tek zorluk MVP'de; ileride Kahraman modu.
- Boss'larda **faz sistemi**: %100-70, %70-40, %40-0, her fazda yeni mekanik.
- Mekanik örnekleri: zemin alanları, kırılabilir kalkan, ekip bölme, enrage zamanlayıcısı (8 dk).
- Ödül: Epik/Efsanevi ekipman, binek, pet, kozmetik.
- **Loot sistemi:** Kişisel loot (herkes kendi ödülünü alır, kavga/hile yok).

### 12.3 Dünya boss'u
Belirli saatlerde (örn. 20:00 ve 22:00) doğar; tüm sunucudan oyuncular katılır; hasara göre ödül. Uyarı bildirimi gönderilir.

### 12.4 Boss tasarım şablonu
```
Boss: [İsim]  | Seviye | Can | Enrage süresi
Faz 1: [mekanikler, ne zaman, çözüm]
Faz 2: ...
Zayıflık: [element]
Ödül tablosu: [eşya, yüzde]
```

---

## 13. PvP

| Mod | Oyuncu | Açıklama |
|---|---|---|
| **Arena 1v1 / 3v3** | 2-6 | Gerçek zamanlı, sezonluk sıralama, ELO tabanlı |
| **Colosseum** | 1v1 turnuva | Haftalık eleme turnuvası, kozmetik ödül |
| **Saha savaşı** | Sınırsız | Tarafsız bölgede iki fraksiyon çatışır; bölge kontrol noktası |
| **Rakip kamp saldırısı** | Parti/Lonca | Rakip fraksiyonun sınır kampına baskın |
| **Düello** | 1v1 | Her yerde, ödül yok, eğlence |

### 13.1 PvP dengesi
- **PvP dengeleme katsayısı:** PvP'de hasar ×0.6, iyileştirme ×0.7, CC süresi ×0.5.
- **Ekipman normalleştirme (Arena):** Arena'da ekipman farkı %50 sıkıştırılır (para gücü azalır).
- **Sezon:** 8 hafta. Sezon sonu: ünvan + kozmetik + binek.
- **Eşleştirme:** ELO ±150 aralığı, 30 sn sonra genişler.

### 13.2 Saha savaşı kuralları
- Haritada 3 kontrol noktası; kontrol eden fraksiyon puan toplar.
- 30 dk'da en çok puan toplayan taraf kazanır; ödül: fraksiyon puanı + altın + malzeme.
- Seviye 30 altı oyuncular girmez; **level eşitleme yok** (ama seviye farkı hasarı sınırlandırır).
- Hile/trol önleme: AFK oyuncu 2 dk sonra atılır.

---

## 14. LONCA SİSTEMİ

- Kurulum: Seviye 20, 50.000 altın.
- Üye: 30 ile başlar, lonca seviyesiyle 100'e çıkar. Rütbeler: Lider, Subay, Üye, Çaylak.
- **Lonca seviyesi (1-10):** Üyelerin katkısıyla (altın/malzeme bağışı + görevler) yükselir.
- **Lonca avantajları:** Küçük pasif bonuslar (+%2 XP, +%2 altın gibi, **toplam üst sınır %10**), lonca deposu, lonca dükkânı.
- **Lonca etkinlikleri:** Lonca boss'u (haftalık), lonca savaşı (sezonluk), günlük lonca görevleri.
- **Lonca sohbeti, duyuru panosu, üye listesi, katkı sıralaması.**
- **Hile önleme:** Bağış limiti günlük, lider devri 7 gün ceza.

---

## 15. SOSYAL SİSTEMLER

| Sistem | Detay |
|---|---|
| **Sohbet** | Dünya, Bölge, Parti, Lonca, Fısıltı, Sistem kanalları. Hız sınırı: 1 mesaj/3 sn |
| **Arkadaşlar** | 100 slot, çevrimiçi durum, kolay parti daveti |
| **Parti** | 4 kişi (zindan), 16 kişi (raid grubu). Parti XP bonusu +%10 |
| **Posta** | Sistem ödülleri, oyuncudan oyuncuya (ekli eşya, 7 gün) |
| **Ticaret (1'e 1)** | İki taraf onayı, kilitleme, 5 sn bekleme |
| **Emotelar** | 20 emote (kozmetik emote ileride) |
| **Engelleme/Şikayet** | Her oyuncu profilinde ve sohbette (Google Play zorunluluğu) |
| **Küfür filtresi** | 20 dil için temel filtre + bildirim sistemi |
| **Çeviri** | Dünya sohbetinde opsiyonel otomatik çeviri (ileri faz) |

---

## 16. EKONOMİ VE MONETİZASYON

### 16.1 Para birimleri
| Birim | Nasıl kazanılır | Kullanım |
|---|---|---|
| **Altın** | Oyun içi (canavar, görev, satış) | Tamir, craft, müzayede, güçlendirme |
| **Elmas** (premium) | Gerçek para + az miktarda oyunla | Kozmetik, kolaylık, sezon bileti |
| **Fraksiyon puanı** | Saha savaşı, fraksiyon görevleri | Fraksiyon dükkânı |
| **Arena puanı** | PvP | Arena dükkânı |
| **Lonca puanı** | Lonca katkısı | Lonca dükkânı |

### 16.2 Müzayede (Auction House)
- Satış süresi 12/24/48 saat. Listeleme ücreti %2, satış vergisi %5 (altın yok edici; enflasyon önleme).
- Fiyat aralığı sınırı (taban/tavan), spam listeleme önleme.
- Elmas ile alınan eşya **müzayedede satılamaz** (gold-farming önleme).

### 16.3 Altın musluk/lavabo dengesi
- **Musluk:** Canavar drop, görev, satış.
- **Lavabo:** Tamir, güçlendirme, müzayede vergisi, binek/pet satın alma, lonca bağışı, kozmetik taşı.
- Haftalık ekonomi raporu (toplam altın, ortalama fiyat) ile müdahale.

### 16.4 Monetizasyon prensibi: "Güç satılmaz"
**Satılabilir:**
- Kozmetik: kostüm, binek görünümü, pet görünümü, kanat, ünvan çerçevesi
- Kolaylık: ek karakter slotu, ek envanter (sınırlı), isim değiştirme, fraksiyon transferi
- **Sezon bileti (Battle Pass):** Ücretsiz + ücretli kolu, ücretli kolda **sadece kozmetik ve kolaylık**
- Reklamsız deneyim yoktur (zaten reklam yok); isteğe bağlı "ödüllü reklam" (+günlük bonus, max 3)

**Satılamaz:**
- Savaş gücü veren ekipman, XP boostu (ücretli), güçlendirme garantisi, doğrudan stat satışı.

### 16.5 Rastgele ödül (gacha) kuralı
- Rastgele kutu kullanılacaksa **olasılıklar oyun içinde net gösterilecek** (Google Play şartı).
- Kutulardan **sadece kozmetik** çıkar; garanti ve pity sistemi var.

---

## 17. ARAYÜZ (UI/UX) VE EKRAN LİSTESİ

### 17.1 Ekranlar
1. Açılış / Yükleme (versiyon kontrol, güncelleme)
2. Giriş (Google Play Games / e-posta / misafir)
3. Sunucu seçimi
4. Karakter listesi (3 slot)
5. Karakter oluşturma (fraksiyon, ırk, sınıf, görünüm)
6. **Ana HUD** (Bölüm 6.1)
7. Karakter paneli (stat, ekipman)
8. Envanter
9. Skill paneli
10. Pet paneli
11. Binek paneli
12. Görev günlüğü
13. Harita (dünya + mini)
14. Sosyal (arkadaş, parti, lonca)
15. Sohbet (kanal sekmeleri)
16. Müzayede
17. Mağaza (elmas)
18. Güçlendirme / Craft ekranı
19. Zindan/Raid seçimi
20. Arena
21. Başarımlar
22. Posta
23. Ayarlar (grafik, ses, dil, bildirim, hesap silme, gizlilik)

### 17.2 UX kuralları
- Tek elle oynanabilirlik (başparmak bölgesi).
- Kontrol yerleşimi özelleştirilebilir (buton boyutu/konumu).
- **Grafik ayarı:** Düşük / Orta / Yüksek / Otomatik; FPS sınırı 30/60.
- **Pil tasarrufu modu:** 30 FPS + gölge kapalı.
- Büyük, okunabilir yazı; renk körlüğü modu.
- **Çok dilli:** Başlangıç Türkçe + İngilizce, string dosyaları ile (hardcode metin yasak).

---

## 18. TEKNİK MİMARİ

### 18.1 İstemci teknolojisi (karar tablosu)
| Seçenek | Artı | Eksi | Öneri |
|---|---|---|---|
| **A) Android Studio + Kotlin + libGDX** | Bildiğin ortam, AI Studio ile uyumlu, Kotlin | 3D açık dünya zor, araçlar az | MVP'yi hızlı görmek istiyorsan |
| **B) Unity (C#)** | Gerçek 3D, uçuş, terrain, asset mağazası, çok oyunculu kütüphaneler | Yeni araç öğrenmek gerekir | **Gerçek 3D açık dünya + uçuş istiyorsan en gerçekçisi** |
| **C) Godot** | Hafif, ücretsiz | Mobil 3D MMO için daha az olgun | Küçük ekip için seçenek |

**Benim önerim:** Gerçek World of Prandis hissi (3D, uçuş) hedefliyorsan **Unity**. Mevcut Android Studio akışında kalacaksan **libGDX ile 2.5D** (sabit kamera, düşük poligon stilize 3D) MVP yap. İkisinde de aşağıdaki **veri odaklı mimari** aynı kalır.

### 18.2 İstemci katmanları
```
app/
 ├─ core/          (oyun döngüsü, zaman, event bus, DI)
 ├─ input/         (joystick, buton, buffer)
 ├─ world/         (harita, chunk streaming, LOD, spawn)
 ├─ entity/        (ECS: Component + System)
 ├─ combat/        (hasar, skill, buff, AI)
 ├─ items/         (envanter, ekipman, enhancement)
 ├─ quests/        (görev motoru, diyalog)
 ├─ pets_mounts/   (pet, binek, uçuş)
 ├─ social/        (sohbet, parti, lonca)
 ├─ net/           (WebSocket, protokol, prediction)
 ├─ ui/            (ekranlar, HUD)
 ├─ data/          (JSON yükleyiciler, Room kayıt)
 └─ audio/         (müzik, SFX)
```
- **ECS (Entity-Component-System)** kullanılacak: oyuncu, canavar, NPC, pet aynı sistemden geçer.
- **Veri odaklı:** Eşya, skill, canavar, görev **JSON** dosyalarında; kodda sabit sayı yok.
- **Chunk streaming:** Dünya 64×64 m parçalara bölünür; oyuncu çevresindeki 5×5 parça yüklenir.
- **Object pooling:** Mermi, efekt, hasar rakamı havuzdan gelir (çöp toplama takılması önlenir).
- **LOD ve culling:** Uzak nesne detay düşürme, görüş alanı dışı çizmeme.
- **Sprite/Texture atlas, ASTC doku sıkıştırma**, ses OGG.

### 18.3 Sunucu mimarisi (Faz 8+)
```
Android istemci
   │  TLS + WebSocket (Protobuf)
   ▼
Gateway / Load Balancer
   ├─ Auth servisi (JWT, Google Play girişi)
   ├─ Game server (zone/shard bazlı, 20 Hz tick)
   ├─ Chat servisi
   ├─ Matchmaking (zindan, arena)
   └─ Ekonomi servisi (müzayede, posta)
   │
   ├─ PostgreSQL (kalıcı veri: hesap, karakter, eşya, müzayede)
   ├─ Redis (oturum, çevrimiçi liste, cache, sıralama tabloları)
   └─ Telemetri/Log (Grafana + Loki veya benzeri)
```
- **Teknoloji önerisi:** Kotlin + Ktor (veya Go) + PostgreSQL + Redis. Başlangıçta tek VPS yeter; zamanla ölçeklenir.
- **Sunucu otoriter (authoritative):** Hasar, hareket, drop, ekonomi **sunucuda** hesaplanır. İstemci sadece görüntüler.
- **Ağ ilkeleri:**
  - Tick: 20 Hz; konum güncellemesi sadece değişince gönderilir.
  - **Interest management:** Oyuncu sadece çevresindeki hücreleri (50 m) görür.
  - **İstemci tahmini + uzlaştırma:** Hareket anında yanıt verir, sunucu düzeltir.
  - Mesaj formatı Protobuf (JSON'dan 3-5 kat küçük).
  - Yeniden bağlanma: 60 sn içinde oturum korunur.

### 18.4 Güvenlik ve hile önleme
- Sunucu doğrulaması: hız, cooldown, menzil, kaynak maliyeti.
- Rate limit: her mesaj türü için dakika başı sınır.
- JWT süreli oturum, TLS zorunlu, API anahtarı koda gömülmez.
- Play Integrity API ile sahte/değiştirilmiş uygulama kontrolü.
- Şüpheli davranış logu + otomatik geçici ban + manuel inceleme paneli.
- **Satın alma doğrulaması sunucuda** (Google Play Billing makbuz doğrulama).

### 18.5 Çevrimdışı çekirdek (Faz 1-7)
Sunucudan önce tüm sistemler **yerel Room veritabanı** ile çalışır; ağ katmanı (`net/`) arayüz olarak hazır tutulur, böylece sonra sunucuya bağlamak kolay olur (Repository deseni).

---

## 19. VERİ ŞEMALARI (örnekler)

### 19.1 Eşya (JSON)
```json
{
  "id": "weapon_sword_t1_001",
  "name_key": "item.weapon_sword_t1_001.name",
  "type": "WEAPON",
  "slot": "MAIN_HAND",
  "rarity": "RARE",
  "level_req": 10,
  "classes": ["VANGUARD", "WARDEN"],
  "base_stats": { "weapon_damage": 42, "str": 6 },
  "extra_stat_pool": ["crit_chance", "crit_damage", "vit"],
  "sockets": 1,
  "bind": "BOE",
  "durability": 100,
  "sell_price": 320
}
```

### 19.2 Skill (JSON)
```json
{
  "id": "vanguard_shield_bash",
  "class": "VANGUARD",
  "type": "ACTIVE",
  "cooldown": 8.0,
  "cost": { "resource": "FURY", "amount": 15 },
  "range": 3.0,
  "effects": [
    { "kind": "DAMAGE", "scale": 0.9, "stat": "PHYS_ATK" },
    { "kind": "STUN", "duration": 1.5 }
  ],
  "level_scaling": { "scale_per_level": 0.06 }
}
```

### 19.3 Canavar (JSON)
```json
{
  "id": "mob_crystal_bat",
  "level": 12,
  "hp": 480,
  "phys_atk": 38,
  "defense": 20,
  "behavior": "AGGRESSIVE",
  "aggro_range": 12,
  "leash": 35,
  "skills": ["bite", "screech"],
  "loot_table": "loot_crystal_bat",
  "xp": 54,
  "respawn_sec": 45
}
```

### 19.4 Görev (JSON)
```json
{
  "id": "q_solhaven_010",
  "type": "SIDE",
  "level_req": 6,
  "giver": "npc_aurelis_guard",
  "objectives": [
    { "kind": "KILL", "target": "mob_sand_wolf", "count": 8 },
    { "kind": "TURN_IN", "npc": "npc_aurelis_guard" }
  ],
  "rewards": { "xp": 420, "gold": 80, "items": ["potion_hp_small x3"] }
}
```

### 19.5 Kotlin veri sınıfları (özet)
```kotlin
data class Stats(
    val str: Int = 0, val agi: Int = 0, val int: Int = 0,
    val vit: Int = 0, val spi: Int = 0
)

data class DerivedStats(
    val maxHp: Int, val maxMp: Int, val physAtk: Float, val magAtk: Float,
    val defense: Float, val critChance: Float, val critDamage: Float,
    val blockChance: Float, val dodgeChance: Float, val moveSpeed: Float
)

enum class Rarity { COMMON, UNCOMMON, RARE, EPIC, LEGENDARY }
enum class ItemSlot { MAIN_HAND, OFF_HAND, HEAD, CHEST, HANDS, FEET, NECK, RING1, RING2, CLOAK }
```

### 19.6 Sunucu veritabanı tabloları (özet)
```sql
accounts(id, email, auth_provider, created_at, banned_until)
characters(id, account_id, server_id, name, faction, race, class, level, xp, gold,
           zone_id, pos_x, pos_y, pos_z, created_at, last_login)
items(id, character_id, item_def_id, enhance_level, durability, sockets_json, bound, location)
inventory_slots(character_id, slot_index, item_id)
equipment(character_id, slot, item_id)
skills(character_id, skill_id, level, slot_index)
quests(character_id, quest_id, state, progress_json, updated_at)
pets(id, character_id, pet_def_id, level, exp, active)
mounts(id, character_id, mount_def_id, active)
guilds(id, name, leader_id, level, exp, notice)
guild_members(guild_id, character_id, rank, contribution)
auction_listings(id, seller_id, item_id, price, expires_at, status)
mail(id, to_character_id, from_name, subject, body, attachments_json, expires_at, read)
purchases(id, account_id, product_id, receipt_token, verified_at)
```

---

## 20. YOL HARİTASI (tek kişi + AI için tahmini)

| Faz | İçerik | Tahmini süre | Çıktı |
|---|---|---|---|
| **0** | Teknoloji kararı, proje kurulumu, klasör yapısı, veri formatları | 1 hafta | Boş ama temiz proje |
| **1** | Hareket, kamera, joystick, harita yükleme, chunk | 2-3 hafta | Haritada gezen karakter |
| **2** | Savaş (hedef, temel saldırı, skill, hasar, blok, ölüm), 1 sınıf | 3-4 hafta | Canavar kesilen oyun |
| **3** | Canavar AI, spawn, loot, XP, level | 2 hafta | Seviye atlama döngüsü |
| **4** | Envanter, ekipman, güçlendirme, mağaza NPC | 3 hafta | Eşya sistemi |
| **5** | Görev motoru, NPC, diyalog, harita, günlük görevler | 3 hafta | İlk bölge oynanabilir |
| **6** | Pet, binek, uçuş | 2-3 hafta | Gezme/koleksiyon |
| **7** | 6 sınıf tamam, 1 zindan, 1 boss, yaşam becerileri | 4-6 hafta | **MVP (çevrimdışı)** |
| **8** | Sunucu: giriş, karakter kaydı, hareket/savaş senkronu | 6-8 hafta | İlk çok oyunculu test |
| **9** | Sohbet, parti, lonca, müzayede, posta | 4-6 hafta | Sosyal MMO |
| **10** | Arena, saha savaşı, raid | 4-6 hafta | PvP/PvE endgame |
| **11** | Optimizasyon, güvenlik, kapalı beta, hata düzeltme | 4 hafta | Beta |
| **12** | Play Store yayını, Live-ops (etkinlik, sezon) | sürekli | Yayın |

> Süreler kabadır; bir sistemin testten geçmeden bir sonrakine geçilmesi önerilmez.

---

## 21. AI STUDIO KOMUT ŞABLONLARI

### 21.1 ANA KURAL KOMUTU (her yeni oturumun başına yapıştır)
```
Sen kıdemli bir mobil oyun mühendisisin. Bu proje "Aethermoor" adlı bir mobil açık dünya MMORPG'dir. Ekteki GDD (AETHERMOOR_GDD.md) tek doğruluk kaynağıdır.

KURALLAR:
1. Mimari: ECS + veri odaklı (JSON). Oyun sabitlerini kodda hardcode etme.
2. Klasör yapısı GDD Bölüm 18.2'ye uygun olsun. Her modül ayrı paket.
3. Tüm metinler string kaynaklarında olsun (Türkçe + İngilizce).
4. Sunucu otoriter mimariye hazır ol: oyun mantığı UI'dan ayrı, ağ katmanı arayüz (Repository) ile soyutlansın.
5. Performans: object pooling, GC baskısı yok, 30 FPS orta segment hedef.
6. Her modül için birim test ve kısa bir README yaz.
7. Tek seferde sadece istediğim fazı yaz; başka faza taşma.
8. Kodun derlendiğinden emin ol; derleme hatasını bırakma.
9. Bitirince: yaptıklarını, yapmadıklarını ve bilinen hataları listele.
10. Telif: sadece özgün isim/içerik kullan; başka oyundan isim/görsel alma.
```

### 21.2 FAZ KOMUTLARI

**Faz 0 — Kurulum**
```
Faz 0'ı uygula: Projeyi [Unity/Kotlin-libGDX] ile kur. GDD Bölüm 18.2'deki paket yapısını oluştur. JSON yükleyici (item, skill, mob, quest) ve basit DI/Event Bus yaz. Boş bir sahne açılsın, FPS göstergesi olsun. Derlenebilir bir temel proje ver.
```

**Faz 1 — Hareket ve dünya**
```
Faz 1'i uygula: Sol joystick ile karakter hareketi, kamera takibi, chunk tabanlı harita yükleme (64x64 m, 5x5 parça), LOD ve culling. Test haritası: çimen, ağaç, su, tepe. Hedef: orta segment telefonda 30 FPS.
```

**Faz 2 — Savaş**
```
Faz 2'yi uygula: GDD Bölüm 6'ya göre hedef kilidi, 3'lü temel saldırı kombosu, 6 skill slotu, cooldown/GCD, input buffer, hasar formülü (6.2), kritik, blok, kaçınma, buff/debuff altyapısı, ölüm/diriltme. Sadece Vanguard sınıfını yaz. Hasar rakamları ekranda uçsun. Birim testlerle hasar formülünü doğrula.
```

**Faz 3 — Canavar AI, loot, XP**
```
Faz 3'ü uygula: GDD 6.5'e göre canavar AI (idle, aggro, chase, attack, leash), tehdit tablosu, telegraph alanı, spawn noktaları ve yeniden doğma, loot tablosu, XP eğrisi (7.2), seviye atlama ve stat artışı.
```

**Faz 4 — Eşya**
```
Faz 4'ü uygula: GDD Bölüm 8'e göre envanter (40 slot), ekipman slotları, nadirlik, ekstra stat üretimi, güçlendirme (8.3 tablosu, pity dahil), soket/mücevher, tamir, NPC satıcı. Tüm sayılar JSON'dan gelsin.
```

**Faz 5 — Görev**
```
Faz 5'i uygula: GDD Bölüm 10'a göre görev motoru (kill, collect, talk, reach), NPC ! ve ? işaretleri, diyalog sistemi, görev günlüğü, otomatik yürüme (auto-combat YOK), harita üzerinde görev işareti. 25 örnek görev JSON'u üret.
```

**Faz 6 — Pet, binek, uçuş**
```
Faz 6'yı uygula: GDD Bölüm 9'a göre pet (HER ZAMAN aktif bonus), binek (SADECE binekteyken bonus), uçuş stamina sistemi, Yüksel/Alçal/Hızlan kontrolleri, uçuşa kapalı alan kuralı. Başlangıç peti ve bineği örnek veri olarak ekle.
```

**Faz 7 — Sınıflar, zindan, yaşam becerileri**
```
Faz 7'yi uygula: Kalan 5 sınıfı (Warden, Ranger, Shade, Arcanist, Cleric) GDD 4.3-4.4'e göre ekle. "Kristal Mağara" zindanı (3 ara boss + final), faz sistemli boss, balıkçılık ve madencilik mini oyunları.
```

**Faz 8+ — Sunucu**
```
Faz 8'i uygula: GDD 18.3'e göre Kotlin+Ktor sunucu iskeleti, JWT giriş, WebSocket+Protobuf protokolü, karakter kaydı (PostgreSQL), otoriter hareket ve hasar hesabı, interest management, istemci tahmini ve uzlaştırma. Önce giriş + hareket senkronu, sonra savaş.
```

### 21.3 İyi komut yazma kuralları
- **Tek faz, tek hedef.** "Tüm oyunu yap" demek yerine tek modül iste.
- Her komutta **kabul kriteri** yaz: "Şu ekranda şu çalışmalı, test X geçmeli."
- Hata olunca: hata mesajını, dosya adını ve beklenen davranışı tam yapıştır.
- Her fazdan sonra **git commit** yap ve çalışan sürümü yedekle.
- Büyük dosyaları tek parça yazdırma; modül modül ilerle.

---

## 22. GOOGLE PLAY YAYIN GEREKSİNİMLERİ (yayın öncesi kontrol)

> Kurallar sık değişir; yayın öncesi Play Console'dan güncel halini doğrula.

- İmzalı **.aab**, güncel **targetSdk** gereksinimi, Play App Signing.
- **Gizlilik politikası** (link zorunlu) ve **Data Safety** formu (konum, kimlik, satın alma, sohbet verisi).
- **İçerik derecelendirme** (IARC anketi); sohbet ve PvP varsa buna göre.
- **Kullanıcı üretimli içerik (sohbet):** Şikayet etme, engelleme ve moderasyon araçları şart.
- **Hesap silme:** Oyun içinden ve web üzerinden hesap/veri silme yolu şart.
- **Satın alma:** Dijital ürünler için Google Play Billing; makbuz sunucuda doğrulanır.
- **Rastgele ödül:** Olasılık bildirimi şart.
- Yeni kişisel geliştirici hesabı için **kapalı test** şartı olabilir; Play Console'dan kontrol et.
- Native kütüphane kullanıyorsan güncel mimari/sayfa boyutu gereksinimlerini kontrol et.
- Mağaza varlıkları: 512×512 ikon, 1024×500 grafik, en az 2 ekran görüntüsü, kısa (80 karakter) ve uzun açıklama.
- APK/AAB boyutu: 150 MB üstü için Play Asset Delivery kullan.

---

## 23. TEST, KALİTE VE TELEMETRİ

- **Birim test:** Hasar formülü, XP eğrisi, enhancement şansı, loot tabloları.
- **Entegrasyon test:** Görev akışı, envanter, ticaret.
- **Performans testi:** 3 farklı cihaz sınıfı (düşük/orta/üst), 30 dk oyun, sıcaklık ve pil ölçümü.
- **Ağ testi:** Yüksek ping (200-400 ms), paket kaybı, bağlantı kopması.
- **Beta:** Kapalı beta 50-200 oyuncu; hata raporu ve geri bildirim formu.
- **Telemetri (kişisel veri minimumda):** Oturum süresi, seviye dağılımı, görev terk oranı, ölüm noktaları, ekonomi akışı, çökme raporu (Firebase Crashlytics).
- **Denge panosu:** Sınıf kazanma oranları, ortalama DPS, altın akışı.

---

## 24. RİSKLER VE ÖNLEMLER

| Risk | Önlem |
|---|---|
| Kapsam çok büyük | MVP küçük tut, çevrimdışı önce, faz faz |
| AI'nın tutarsız kod üretmesi | Ana kural komutu, modül sınırı, her fazda test + commit |
| Kontrol gecikmesi / ağır performans | Erken profil çıkarma, input ≤100 ms hedefi, LOD |
| Sunucu maliyeti | Tek VPS ile başla, kullanıcı artınca ölçekle |
| Hile / ekonomi bozulması | Otoriter sunucu, vergi, limitler, loglar |
| Telif ihlali | Özgün isim/görsel/ses; lisanslı veya kendi üretimin |
| Play Store reddi | Bölüm 22 listesi, erken kapalı test |
| Pay-to-win algısı | Güç satma, olasılık şeffaflığı |
| Tükenme (tek kişi) | Haftalık küçük hedefler, çalışan sürümü sürekli koru |

---

## EK: HIZLI BAŞLANGIÇ ÖZETİ

1. Bölüm 18.1'den **Unity mi libGDX mi** karar ver.
2. Bölüm 21.1 **Ana Kural Komutu** + bu dokümanı AI Studio'ya yükle.
3. **Faz 0 komutunu** gönder, çalışan boş projeyi al, git'e kaydet.
4. Fazları sırayla ilerlet; her faz sonunda test et.
5. Önce **çevrimdışı MVP** (Faz 7), sonra sunucu (Faz 8+).

*Son güncelleme: 1 Aralık 2026 — v1.0*
