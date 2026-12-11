package com.flacplay.player;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Random;

public class Mp3Warn {
  static final String[] W = {
    "Attention: this is an MP3. The player physically cannot turn a lossy format into lossless, so please don't complain about sound quality. Use lossless tracks (FLAC, WAV) instead.",
    "Внимание: это MP3. Плеер физически не может сделать из формата с потерями формат без потерь, поэтому не стоит жаловаться на качество звука. Скачивайте треки в lossless-форматах (FLAC, WAV).",
    "Увага: це MP3. Плеєр фізично не може зробити з формату з втратами формат без втрат, тому не варто скаржитися на якість звуку. Завантажуйте треки в lossless-форматах (FLAC, WAV).",
    "Увага: гэта MP3. Плэер фізічна не можа зрабіць з фармату са стратамі фармат без страт, таму не варта скардзіцца на якасць гуку. Спампоўвайце трэкі ў lossless-фарматах (FLAC, WAV).",
    "Uwaga: to jest MP3. Odtwarzacz fizycznie nie jest w stanie zamienić formatu stratnego na bezstratny, więc nie narzekaj na jakość dźwięku. Używaj utworów w formatach bezstratnych (FLAC, WAV).",
    "Achtung: Das ist eine MP3. Der Player kann ein verlustbehaftetes Format physikalisch nicht in ein verlustfreies verwandeln, beschwere dich also nicht über die Klangqualität. Nutze verlustfreie Titel (FLAC, WAV).",
    "Attention : ceci est un MP3. Le lecteur ne peut pas physiquement transformer un format avec pertes en format sans perte, ne vous plaignez donc pas de la qualité sonore. Utilisez des titres sans perte (FLAC, WAV).",
    "Atención: esto es un MP3. El reproductor no puede convertir físicamente un formato con pérdida en uno sin pérdida, así que no te quejes de la calidad del sonido. Usa pistas sin pérdida (FLAC, WAV).",
    "Attenzione: questo è un MP3. Il lettore non può fisicamente trasformare un formato con perdita in uno senza perdita, quindi non lamentarti della qualità del suono. Usa brani lossless (FLAC, WAV).",
    "Atenção: isto é um MP3. O player fisicamente não consegue transformar um formato com perdas em sem perdas, então não reclame da qualidade do som. Use faixas lossless (FLAC, WAV).",
    "Dikkat: bu bir MP3. Oynatıcı kayıplı bir formatı fiziksel olarak kayıpsız hale getiremez, bu yüzden ses kalitesinden şikayet etme. Kayıpsız parçalar (FLAC, WAV) kullan.",
    "Let op: dit is een MP3. De speler kan een verliesgevend formaat fysiek niet omzetten in lossless, dus klaag niet over de geluidskwaliteit. Gebruik lossless nummers (FLAC, WAV).",
    "Pozor: toto je MP3. Přehrávač fyzicky nedokáže udělat ze ztrátového formátu bezztrátový, takže si nestěžuj na kvalitu zvuku. Používej bezztrátové skladby (FLAC, WAV).",
    "Observera: det här är en MP3. Spelaren kan fysiskt inte göra ett förlustbehäftat format förlustfritt, så klaga inte på ljudkvaliteten. Använd förlustfria spår (FLAC, WAV).",
    "Atenție: acesta este un MP3. Playerul nu poate transforma fizic un format cu pierderi într-unul fără pierderi, așa că nu te plânge de calitatea sunetului. Folosește piese lossless (FLAC, WAV).",
    "Figyelem: ez egy MP3. A lejátszó fizikailag nem tud veszteséges formátumból veszteségmentest csinálni, ezért ne panaszkodj a hangminőségre. Használj veszteségmentes számokat (FLAC, WAV).",
    "Προσοχή: αυτό είναι MP3. Το πρόγραμμα αναπαραγωγής δεν μπορεί φυσικά να μετατρέψει μια μορφή με απώλειες σε χωρίς απώλειες, γι' αυτό μην παραπονιέσαι για την ποιότητα ήχου. Χρησιμοποίησε κομμάτια lossless (FLAC, WAV).",
    "Внимание: това е MP3. Плейърът физически не може да превърне формат със загуби във формат без загуби, затова не се оплаквайте от качеството на звука. Използвайте lossless песни (FLAC, WAV).",
    "Пажња: ово је MP3. Плејер физички не може да претвори формат са губицима у формат без губитака, зато се не жалите на квалитет звука. Користите lossless песме (FLAC, WAV).",
    "Bemærk: dette er en MP3. Afspilleren kan fysisk ikke gøre et tabsgivende format tabsfrit, så klag ikke over lydkvaliteten. Brug tabsfrie numre (FLAC, WAV).",
    "Huomio: tämä on MP3. Soitin ei fyysisesti voi muuttaa häviöllistä formaattia häviöttömäksi, joten älä valita äänenlaadusta. Käytä häviöttömiä kappaleita (FLAC, WAV).",
    "Obs: dette er en MP3. Spilleren kan fysisk ikke gjøre et tapsbringende format tapsfritt, så ikke klag på lydkvaliteten. Bruk tapsfrie spor (FLAC, WAV).",
    "Perhatian: ini adalah MP3. Pemutar secara fisik tidak bisa mengubah format lossy menjadi lossless, jadi jangan mengeluh soal kualitas suara. Gunakan lagu lossless (FLAC, WAV).",
    "Chú ý: đây là MP3. Trình phát không thể biến định dạng nén mất dữ liệu thành lossless, nên đừng phàn nàn về chất lượng âm thanh. Hãy dùng bài hát lossless (FLAC, WAV).",
    "โปรดทราบ: นี่คือไฟล์ MP3 เครื่องเล่นไม่สามารถเปลี่ยนไฟล์แบบสูญเสียข้อมูลให้เป็นไฟล์ไร้การสูญเสียได้ ดังนั้นอย่าบ่นเรื่องคุณภาพเสียง ควรใช้เพลงแบบ lossless (FLAC, WAV)",
    "注意：これはMP3です。プレーヤーは非可逆形式を可逆形式に変えることは物理的にできないため、音質について文句を言わないでください。可逆形式（FLAC、WAV）の曲を使ってください。",
    "주의: 이것은 MP3입니다. 플레이어는 손실 형식을 무손실로 바꿀 수 없으므로 음질에 대해 불평하지 마세요. 무손실 트랙(FLAC, WAV)을 사용하세요.",
    "注意：这是MP3。播放器无法在物理上把有损格式变成无损，所以请不要抱怨音质。请使用无损曲目（FLAC、WAV）。",
    "تنبيه: هذا ملف MP3. لا يمكن للمشغّل فعليًا تحويل صيغة ذات فقد إلى صيغة بدون فقد، لذا لا تشتكِ من جودة الصوت. استخدم مقاطع بدون فقد (FLAC وWAV).",
    "ध्यान दें: यह MP3 है। प्लेयर भौतिक रूप से लॉसी फ़ॉर्मेट को लॉसलेस नहीं बना सकता, इसलिए ध्वनि गुणवत्ता की शिकायत न करें। लॉसलेस ट्रैक (FLAC, WAV) इस्तेमाल करें।"
  };
  static final String[] SY = {"bl","or","zu","ka","mi","pf","ex","gr","oo","tz","ya","ne","vo","shk","dru","fle","qu","mn","aa","ix"};
  static final Random R = new Random();

  static final String[] EXTRA = {
    " However, you can enable the MP3 Enhancer in the equalizer. It attempts to synthesize plausible high frequencies and boost the bass — it does not restore the original.",
    " Однако в эквалайзере можно включить улучшатель MP3, который пытается достроить правдоподобные высокие частоты и усилить бас — это не восстановление оригинала.",
    " Однак в еквалайзері можна увімкнути покращувач MP3, який намагається добудувати правдоподібні високі частоти та підсилити бас — це не відновлення оригіналу.",
    " Аднак у эквалайзеры можна ўключыць паляпшальнік MP3, які спрабуе сінтэзаваць праўдападобныя высокія частоты і ўзмацніць бас — гэта не аднаўленне арыгінала.",
    " Możesz jednak włączyć w korektorze ulepszacz MP3, który próbuje syntetyzować wiarygodne wysokie częstotliwości i wzmocnić bas — nie przywraca on oryginału.",
    " Im Equalizer kannst du jedoch den MP3-Enhancer aktivieren. Er versucht, plausible hohe Frequenzen zu erzeugen und den Bass zu verstärken – das Original stellt er nicht wieder her.",
    " Cependant, vous pouvez activer l’améliorateur MP3 dans l’égaliseur. Il tente de synthétiser des hautes fréquences plausibles et de renforcer les basses — il ne restaure pas l’original.",
    " Sin embargo, puedes activar el potenciador de MP3 en el ecualizador. Intenta sintetizar frecuencias altas plausibles y reforzar los graves; no restaura el original.",
    " Tuttavia, puoi attivare il miglioratore MP3 nell’equalizzatore. Cerca di sintetizzare alte frequenze plausibili e potenziare i bassi: non ripristina l’originale.",
    " No entanto, você pode ativar o aprimorador de MP3 no equalizador. Ele tenta sintetizar frequências altas plausíveis e reforçar os graves — não recupera o original.",
    " Ancak ekolayzırda MP3 iyileştiriciyi etkinleştirebilirsin. Bu özellik makul yüksek frekanslar sentezlemeye ve bası güçlendirmeye çalışır; orijinali geri getirmez.",
    " Je kunt echter in de equalizer de MP3-verbeteraar inschakelen. Die probeert aannemelijke hoge frequenties te synthetiseren en de bas te versterken — het origineel wordt niet hersteld.",
    " V ekvalizéru však můžeš zapnout vylepšení MP3, které se snaží syntetizovat věrohodné vysoké frekvence a zesílit basy — originál tím neobnoví.",
    " I equalizern kan du däremot aktivera MP3-förbättraren. Den försöker skapa trovärdiga höga frekvenser och förstärka basen – den återställer inte originalet.",
    " Totuși, poți activa îmbunătățitorul MP3 din egalizator. Acesta încearcă să sintetizeze frecvențe înalte plauzibile și să amplifice basul — nu restaurează originalul.",
    " Az equalizerben azonban bekapcsolhatod az MP3-javítót, amely megpróbál hihető magas frekvenciákat szintetizálni és erősíteni a basszust — az eredetit nem állítja helyre.",
    " Ωστόσο, μπορείς να ενεργοποιήσεις τη βελτίωση MP3 από τον ισοσταθμιστή. Προσπαθεί να συνθέσει εύλογες υψηλές συχνότητες και να ενισχύσει τα μπάσα — δεν αποκαθιστά το πρωτότυπο.",
    " В еквалайзера обаче можете да включите подобрителя за MP3. Той се опитва да синтезира правдоподобни високи честоти и да усили баса — не възстановява оригинала.",
    " Ипак, у еквилајзеру можете да укључите MP3 побољшивач. Он покушава да синтетише уверљиве високе фреквенције и појача бас — не обнавља оригинал.",
    " Du kan dog aktivere MP3-forbedringen i equalizeren. Den forsøger at syntetisere realistiske høje frekvenser og forstærke bassen — den genskaber ikke originalen.",
    " Voit kuitenkin ottaa MP3-parannuksen käyttöön taajuuskorjaimessa. Se yrittää syntesoida uskottavia korkeita taajuuksia ja vahvistaa bassoa — se ei palauta alkuperäistä.",
    " Du kan imidlertid slå på MP3-forbedring i equalizeren. Den prøver å syntetisere troverdige høye frekvenser og forsterke bassen — den gjenoppretter ikke originalen.",
    " Namun, kamu bisa mengaktifkan Peningkat MP3 di equalizer. Fitur ini mencoba menyintesis frekuensi tinggi yang masuk akal dan memperkuat bass — bukan memulihkan suara aslinya.",
    " Tuy nhiên, bạn có thể bật tính năng cải thiện MP3 trong bộ cân bằng âm thanh. Tính năng này cố gắng tổng hợp các dải cao hợp lý và tăng âm trầm — chứ không khôi phục bản gốc.",
    " อย่างไรก็ตาม คุณสามารถเปิดใช้ตัวปรับปรุง MP3 ในอีควอไลเซอร์ได้ โดยจะพยายามสังเคราะห์ความถี่สูงที่ฟังดูสมเหตุสมผลและเพิ่มเสียงเบส — แต่ไม่ได้กู้คืนเสียงต้นฉบับ",
    " ただし、イコライザーでMP3エンハンサーを有効にできます。もっともらしい高音域を合成し、低音を強調しますが、元の音源を復元するものではありません。",
    " 다만 이퀄라이저에서 MP3 향상 기능을 켤 수 있습니다. 이 기능은 그럴듯한 고주파를 합성하고 저음을 강화하려고 하지만 원본을 복원하지는 않습니다.",
    " 不过，你可以在均衡器中启用 MP3 增强器。它会尝试合成听起来自然的高频并增强低音，但无法还原原始音频。",
    " ومع ذلك، يمكنك تفعيل مُحسِّن MP3 من خلال معادل الصوت. تحاول هذه الميزة توليد ترددات عالية معقولة وتعزيز الجهير، لكنها لا تستعيد الصوت الأصلي.",
    " हालाँकि, आप इक्वलाइज़र में MP3 एन्हांसर चालू कर सकते हैं। यह स्वाभाविक लगने वाली उच्च आवृत्तियाँ बनाने और बास बढ़ाने की कोशिश करता है — लेकिन मूल ऑडियो को वापस नहीं ला सकता।"
  };

  static String text() {
    int i = I18n.index();
    if (i >= 0 && i < W.length) return W[i] + (i < EXTRA.length ? EXTRA[i] : "");
    StringBuilder b = new StringBuilder("MP3! ");
    for (int k = 0; k < 9; k++) {
      int n = 2 + R.nextInt(3);
      for (int j = 0; j < n; j++) b.append(SY[R.nextInt(SY.length)]);
      b.append(' ');
    }
    return b.toString().trim() + ".";
  }

  public static void update(Context c, Track t, TextView anchor) {
    try {
      ViewGroup p = (ViewGroup) anchor.getParent();
      TextView w = (TextView) p.findViewWithTag("mp3warn");
      boolean lossy = t.path.toLowerCase().endsWith(".mp3");
      float d = c.getResources().getDisplayMetrics().density;
      if (w == null) {
        if (!lossy) return;
        w = new TextView(c);
        w.setTag("mp3warn");
        w.setTextSize(12);
        w.setTextColor(0xFFFFC266);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x33FFB020); g.setCornerRadius(12 * d);
        w.setBackground(g);
        int pd = (int) (10 * d);
        w.setPadding(pd, pd, pd, pd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = (int) (8 * d);
        p.addView(w, p.indexOfChild(anchor) + 1, lp);
      }
      w.setVisibility(lossy ? android.view.View.VISIBLE : android.view.View.GONE);
      if (lossy) w.setText(text());
    } catch (Throwable e) {}
  }
}
