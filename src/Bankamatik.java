import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class Bankamatik {
    static final double MAX_GUNLUK_CEKIM = 5000;
    static final double MAX_GUNLUK_YATIRMA = 10000;

    // ANSI renk kodları
    static final String KIRMIZI = "\u001B[31m";
    static final String YESIL = "\u001B[32m";
    static final String MAVI = "\u001B[34m";
    static final String RESET = "\u001B[0m";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Map<String, String> users = new HashMap<>();
        Map<String, Double> balances = new HashMap<>();
        Map<String, Double> gunlukCekim = new HashMap<>();
        Map<String, Double> gunlukYatirma = new HashMap<>();

        // users.txt oku veya oluştur
        File userFile = new File("users.txt");
        try {
            if (!userFile.exists()) userFile.createNewFile();
            BufferedReader reader = new BufferedReader(new FileReader(userFile));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length == 2) users.put(parts[0].trim(), parts[1].trim());
            }
            reader.close();
        } catch (IOException e) {
            System.out.println(KIRMIZI + "Kullanıcı dosyası okunamadı!" + RESET);
            System.exit(1);
        }

        // balances.txt oku veya oluştur
        File balanceFile = new File("balances.txt");
        try {
            if (!balanceFile.exists()) balanceFile.createNewFile();
            else {
                BufferedReader reader = new BufferedReader(new FileReader(balanceFile));
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split(",");
                    if (parts.length == 2) balances.put(parts[0].trim(), Double.parseDouble(parts[1].trim()));
                }
                reader.close();
            }
        } catch (IOException e) {
            System.out.println(KIRMIZI + "Bakiye dosyası okunamadı!" + RESET);
            System.exit(1);
        }

        String girisKullanici = "";
        while (true) {
            System.out.println(MAVI + "--- Bankamatik ---" + RESET);
            System.out.println("1. Giriş Yap");
            System.out.println("2. Hesap Oluştur");
            System.out.print(MAVI + "Seçiminiz: " + RESET);
            int secim;
            try {
                secim = Integer.parseInt(scanner.nextLine());
            } catch (Exception e) {
                System.out.println(KIRMIZI + "Hatalı seçim!" + RESET);
                continue;
            }

            if (secim == 1) { // Login
                int hak = 3;
                boolean girisBasarili = false;
                while (hak > 0) {
                    System.out.print(MAVI + "Kullanıcı Adı: " + RESET);
                    String username = scanner.nextLine();
                    System.out.print(MAVI + "Şifre: " + RESET);
                    String password = scanner.nextLine();
                    String hash = hashSifre(password);

                    if (users.containsKey(username) && users.get(username).equals(hash)) {
                        girisBasarili = true;
                        girisKullanici = username;
                        System.out.println(YESIL + "Giriş başarılı!" + RESET);
                        break;
                    } else {
                        hak--;
                        System.out.println(KIRMIZI + "Hatalı kullanıcı adı veya şifre! Kalan hakkınız: " + hak + RESET);
                    }
                }
                if (!girisBasarili) {
                    System.out.println(KIRMIZI + "3 kez hatalı giriş yaptınız. Program kapatılıyor." + RESET);
                    System.exit(0);
                }
                break;
            } else if (secim == 2) { // Signup
                System.out.println("Kullanıcı adınız İsim Soyad şeklinde araya boşluk bırakılarak girilmelidir! ");
                System.out.println("İsim Soyad büyük harf ile başlamalıdır");
                System.out.print(MAVI + "Yeni kullanıcı adı : " + RESET);
                String newUser = scanner.nextLine().trim();

                // Kullanıcı adı kontrol
                if (!isValidIsimSoyisim(newUser)) {
                    System.out.println(KIRMIZI + "Geçersiz isim! İsim ve soyisim büyük harf ile başlamalı ve en az 2 harf olmalı." + RESET);
                    continue;
                }
                if (users.containsKey(newUser)) {
                    System.out.println(KIRMIZI + "Bu kullanıcı adı zaten var!" + RESET);
                    continue;
                }
                System.out.print(MAVI + "Şifre (sadece rakam, en az 4 hane): " + RESET);
                String newPass = scanner.nextLine().trim();
                if (!newPass.matches("\\d+")) {
                    System.out.println(KIRMIZI + "Şifre sadece rakam olmalı!" + RESET);
                    continue;
                }
                if (newPass.length() < 4) {
                    System.out.println(KIRMIZI + "Şifre en az 4 haneli olmalı!" + RESET);
                    continue;

                }

                String hash = hashSifre(newPass);
                users.put(newUser, hash);
                balances.put(newUser, 1000.0);
                kaydetUsers(users);
                kaydetBakiye(balances);
                System.out.println(YESIL + "Hesap oluşturuldu! Giriş yapabilirsiniz." + RESET);
            } else {
                System.out.println(KIRMIZI + "Geçersiz seçim!" + RESET);
            }
        }

        // Günlük limitleri başlat
        if (!gunlukCekim.containsKey(girisKullanici)) gunlukCekim.put(girisKullanici, 0.0);
        if (!gunlukYatirma.containsKey(girisKullanici)) gunlukYatirma.put(girisKullanici, 0.0);

        // Bankamatik Menüsü
        while (true) {
            System.out.println("\n" + MAVI + "--- Menü ---" + RESET);
            System.out.println("1. Bakiye Görüntüle");
            System.out.println("2. Para Yatır");
            System.out.println("3. Para Çek");
            System.out.println("4. İşlem Geçmişi");
            System.out.println("5. Hesap Sil");
            System.out.println("6. Çıkış");
            System.out.print(MAVI + "Seçiminiz: " + RESET);

            int secim;
            try {
                secim = Integer.parseInt(scanner.nextLine());
            } catch (Exception e) {
                System.out.println(KIRMIZI + "Hatalı giriş! Sayı girin." + RESET);
                continue;
            }

            double bakiye = balances.get(girisKullanici);

            switch (secim) {
                case 1:
                    System.out.println(YESIL + "Mevcut bakiye: " + bakiye + " TL" + RESET);
                    logIslem(girisKullanici, "Bakiye görüntüleme", bakiye);
                    break;
                case 2:
                    System.out.print(MAVI + "Yatırmak istediğiniz miktar: " + RESET);
                    double yatir;
                    try {
                        yatir = Double.parseDouble(scanner.nextLine());
                    } catch (Exception e) {
                        System.out.println(KIRMIZI + "Geçersiz miktar!" + RESET);
                        break;
                    }
                    if (gunlukYatirma.get(girisKullanici) + yatir > MAX_GUNLUK_YATIRMA) {
                        System.out.println(KIRMIZI + "Günlük limit aşıldı!" + RESET);
                    } else {
                        bakiye += yatir;
                        balances.put(girisKullanici, bakiye);
                        gunlukYatirma.put(girisKullanici, gunlukYatirma.get(girisKullanici) + yatir);
                        System.out.println(YESIL + yatir + " TL yatırıldı. Yeni bakiye: " + bakiye + RESET);
                        logIslem(girisKullanici, "Para yatır: " + yatir + " TL", bakiye);
                        kaydetBakiye(balances);
                    }
                    break;
                case 3:
                    System.out.print(MAVI + "Çekmek istediğiniz miktar: " + RESET);
                    double cek;
                    try {
                        cek = Double.parseDouble(scanner.nextLine());
                    } catch (Exception e) {
                        System.out.println(KIRMIZI + "Geçersiz miktar!" + RESET);
                        break;
                    }
                    if (gunlukCekim.get(girisKullanici) + cek > MAX_GUNLUK_CEKIM) {
                        System.out.println(KIRMIZI + "Günlük limit aşıldı!" + RESET);
                    } else if (cek <= bakiye) {
                        bakiye -= cek;
                        balances.put(girisKullanici, bakiye);
                        gunlukCekim.put(girisKullanici, gunlukCekim.get(girisKullanici) + cek);
                        System.out.println(YESIL + cek + " TL çekildi. Yeni bakiye: " + bakiye + RESET);
                        logIslem(girisKullanici, "Para çek: " + cek + " TL", bakiye);
                        kaydetBakiye(balances);
                    } else {
                        System.out.println(KIRMIZI + "Yetersiz bakiye!" + RESET);
                        logIslem(girisKullanici, "Çekme başarısız: " + cek + " TL", bakiye);
                    }
                    break;
                case 4:
                    gosterIslemGecmisi(girisKullanici);
                    break;
                case 5:
                    System.out.print(KIRMIZI + "Hesabınızı silmek istediğinize emin misiniz? (E/H): " + RESET);
                    String cevap = scanner.nextLine().trim().toUpperCase();
                    if (cevap.equals("E")) {
                        users.remove(girisKullanici);
                        balances.remove(girisKullanici);
                        kaydetUsers(users);
                        kaydetBakiye(balances);
                        File logDosya = new File("log_" + girisKullanici + ".txt");
                        if (logDosya.exists()) logDosya.delete();
                        System.out.println(YESIL + "Hesabınız silindi. Programdan çıkılıyor." + RESET);
                        System.exit(0);
                    } else {
                        System.out.println(MAVI + "Hesap silme iptal edildi." + RESET);
                    }
                    break;
                case 6:
                    System.out.println(MAVI + "Çıkış yapılıyor." + RESET);
                    System.exit(0);
                default:
                    System.out.println(KIRMIZI + "Geçersiz seçim!" + RESET);
            }
        }
    }

    // Şifreyi hash'le
    public static String hashSifre(String sifre) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(sifre.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return sifre;
        }
    }

    // Kullanıcı adı kontrol
    public static boolean isValidIsimSoyisim(String isimSoyisim) {
        if (!isimSoyisim.contains(" ")) return false;
        String[] parts = isimSoyisim.trim().split(" ");
        if (parts.length != 2) return false;
        for (String s : parts) {
            if (s.length() < 2) return false;
            if (!Character.isUpperCase(s.charAt(0))) return false;
        }
        return true;
    }

    // Kullanıcıyı kaydet
    public static void kaydetUsers(Map<String, String> users) {
        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter("users.txt"));
            for (Map.Entry<String, String> entry : users.entrySet()) {
                writer.write(entry.getKey() + "," + entry.getValue());
                writer.newLine();
            }
            writer.close();
        } catch (IOException e) {
            System.out.println(KIRMIZI + "Kullanıcı kaydedilemedi!" + RESET);
        }
    }

    // Bakiye dosyası
    public static void kaydetBakiye(Map<String, Double> balances) {
        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter("balances.txt"));
            for (Map.Entry<String, Double> entry : balances.entrySet()) {
                writer.write(entry.getKey() + "," + entry.getValue());
                writer.newLine();
            }
            writer.close();
        } catch (IOException e) {
            System.out.println(KIRMIZI + "Bakiye kaydedilemedi!" + RESET);
        }
    }

    // İşlem logu
    public static void logIslem(String kullanici, String islem, double bakiye) {
        String logDosya = "log_" + kullanici + ".txt";
        try {
            BufferedWriter writer = new BufferedWriter(new FileWriter(logDosya, true));
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
            writer.write("[" + dtf.format(LocalDateTime.now()) + "] " + islem + " | Yeni bakiye: " + bakiye);
            writer.newLine();
            writer.close();
        } catch (IOException e) {
            System.out.println(KIRMIZI + "Log yazılamadı!" + RESET);
        }
    }

    // İşlem geçmişi göster
    public static void gosterIslemGecmisi(String kullanici) {
        String logDosya = "log_" + kullanici + ".txt";
        File file = new File(logDosya);
        if (!file.exists()) {
            System.out.println(MAVI + "Henüz işlem geçmişiniz yok." + RESET);
            return;
        }
        System.out.println(MAVI + "--- İşlem Geçmişi (" + kullanici + ") ---" + RESET);
        try {
            BufferedReader reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }
            reader.close();
        } catch (IOException e) {
            System.out.println(KIRMIZI + "İşlem geçmişi okunamadı!" + RESET);
        }
    }
}