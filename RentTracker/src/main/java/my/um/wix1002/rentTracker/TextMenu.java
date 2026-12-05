package my.um.wix1002.rentTracker;
import java.util.Scanner;

public class TextMenu {
    public static void main(String[] args) {
        // 1. Betulkan constructor (perlu 2 parameter)
        RentalManager manager = new RentalManager(10, 50); 
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n--- SISTEM SEWA RUMAH ---");
            System.out.println("1. Tambah Unit");
            System.out.println("2. Login Penyewa");
            System.out.println("3. Lihat Laporan");
            System.out.println("4. Keluar");
            System.out.print("Pilihan anda: ");
            
            int choice = scanner.nextInt();
            scanner.nextLine(); 

            switch (choice) {
                case 1:
                    System.out.print("Masukkan Unit ID: ");
                    String id = scanner.nextLine();
                    System.out.print("Masukkan Password: ");
                    String pass = scanner.nextLine();
                    // 2. Betulkan cara tambah unit (ikut constructor Property/House anda)
                    // Kalau Property anda perlukan nama & sewa, masukkan di sini:
                    try {
                        // Contoh: Kalau guna House
                        manager.addHouseUnit(id, pass, "Penyewa Baru", 500.0, "JANUARY");
                        System.out.println("Unit berjaya ditambah!");
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                    break;
                case 2:
                    System.out.print("Unit ID: ");
                    String loginId = scanner.nextLine();
                    System.out.print("Password: ");
                    String loginPass = scanner.nextLine();
                    
                    // 3. Betulkan cara login (guna authenticateTenant)
                    boolean isLogin = manager.authenticateTenant(loginId, loginPass);
                    if (isLogin) {
                        System.out.println("Login Berjaya!");
                    } else {
                        System.out.println("Login Gagal.");
                    }
                    break;
                case 3:
                    System.out.println(manager.buildStatusReport());
                    break;
                case 4:
                    running = false;
                    break;
            }
        }
        scanner.close();
    }
}
