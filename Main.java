import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    private static final int ACCOUNTS = 10;
    private static final int TRANSFERS = 10000;
    private static final int THREADS = 8;

    public static void main(String[] args) throws InterruptedException, IOException {
        Bank bank = new Bank();
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < ACCOUNTS; i++) {
            ids.add(bank.createAccount(1000));
        }

        bank.deposit(ids.get(0), 500);
        bank.withdraw(ids.get(1), 300);
        bank.withdraw(ids.get(2), 5000); 
        bank.transfer(ids.get(0), ids.get(1), 200);

        long totalBefore = bank.getTotalBalance();
        System.out.println("Сумма до переводов: " + totalBefore);

        AtomicInteger success = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();

        ExecutorService executor = Executors.newFixedThreadPool(THREADS);
        for (int i = 0; i < TRANSFERS; i++) {
            executor.execute(() -> {
                Random random = new Random();
                int from = random.nextInt(ACCOUNTS);
                int to = (from + 1 + random.nextInt(ACCOUNTS - 1)) % ACCOUNTS;
                long amount = random.nextInt(500) + 1;

                if (bank.transfer(ids.get(from), ids.get(to), amount)) {
                    success.incrementAndGet();
                } else {
                    failed.incrementAndGet();
                }
            });
        }
        executor.shutdown(); 
        if (!executor.awaitTermination(1, TimeUnit.MINUTES)) {
            System.out.println("Переводы не успели завершиться!");
            executor.shutdownNow();
            return;
        }

        long totalAfter = bank.getTotalBalance();

        bank.printAccounts();
        System.out.println("Успешных переводов: " + success.get());
        System.out.println("Отказов: " + failed.get());
        System.out.println("Сумма после переводов: " + totalAfter);
        System.out.println("Сумма сохранилась: " + (totalBefore == totalAfter));
        System.out.println("Есть отрицательные балансы: " + bank.hasNegativeBalance());

        bank.saveJournal("journal.txt");
        System.out.println("Записей в журнале: " + bank.getJournalSize() + " (файл journal.txt)");
    }
}
