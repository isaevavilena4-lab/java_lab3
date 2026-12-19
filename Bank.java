import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class Bank {
    private final Map<Integer, Account> accounts = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<String> journal = new ConcurrentLinkedQueue<>();
    private final AtomicInteger nextId = new AtomicInteger(1);

    public int createAccount(long startBalance) {
        if (startBalance < 0) {
            throw new IllegalArgumentException("Начальный баланс не может быть отрицательным");
        }
        int id = nextId.getAndIncrement();
        accounts.put(id, new Account(id, startBalance));
        log("Создан счет " + id + ", баланс " + startBalance);
        return id;
    }

    public void deposit(int id, long amount) {
        checkAmount(amount);
        Account acc = getAccount(id);
        synchronized (acc) {
            acc.deposit(amount);
            log("Пополнение счет " + id + " на " + amount);
        }
    }

    public boolean withdraw(int id, long amount) {
        checkAmount(amount);
        Account acc = getAccount(id);
        synchronized (acc) {
            boolean ok = acc.withdraw(amount);
            log("Снятие со счета " + id + " суммы " + amount + (ok ? "" : " - ОТКАЗ, мало денег"));
            return ok;
        }
    }

    public boolean transfer(int fromId, int toId, long amount) {
        checkAmount(amount);
        if (fromId == toId) {
            throw new IllegalArgumentException("Нельзя перевести на тот же счет");
        }
        Account from = getAccount(fromId);
        Account to = getAccount(toId);
        Account first = fromId < toId ? from : to;
        Account second = fromId < toId ? to : from;

        synchronized (first) {
            synchronized (second) {
                boolean ok = from.withdraw(amount);
                if (ok) {
                    to.deposit(amount);
                }
                log("ПЕРЕВОД " + fromId + " -> " + toId + ", сумма " + amount
                        + (ok ? "" : " - ОТКАЗ, мало денег"));
                return ok;
            }
        }
    }

    public long getBalance(int id) {
        return getAccount(id).getBalance();
    }
    public long getTotalBalance() {
        return accounts.values().stream()
                .mapToLong(Account::getBalance)
                .sum();
    }

    public boolean hasNegativeBalance() {
        return accounts.values().stream().anyMatch(a -> a.getBalance() < 0);
    }

    public void printAccounts() {
        accounts.values().forEach(a ->
                System.out.println("Счет " + a.getId() + ": " + a.getBalance()));
    }

    public int getJournalSize() {
        return journal.size();
    }

    public void saveJournal(String fileName) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(fileName))) {
            journal.forEach(out::println);
        }
    }

    private Account getAccount(int id) {
        Account acc = accounts.get(id);
        if (acc == null) {
            throw new IllegalArgumentException("Нет счета с номером " + id);
        }
        return acc;
    }

    private void checkAmount(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }
    }

    private void log(String message) {
        journal.add("[" + Thread.currentThread().getName() + "] " + message);
    }
}
