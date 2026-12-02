package com.example.atmbankingsimulator;

import com.example.atmbankingsimulator.model.Account;
import com.example.atmbankingsimulator.service.AtmException;
import com.example.atmbankingsimulator.service.AtmService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ConcurrencyDemo {
    public static void main(String[] args) throws Exception {
        AtmService service = new AtmService();
        Account acct = service.login("1000000001", "1234");
        int id = acct.getAccountId();
        System.out.println("Starting balance: " + service.refreshAccount(id).getBalance());

        BigDecimal[] amounts = { new BigDecimal("400.00"), new BigDecimal("400.00") };
        CountDownLatch ready = new CountDownLatch(amounts.length); // both threads are set up
        CountDownLatch go = new CountDownLatch(1);                 // the starting gun
        ExecutorService pool = Executors.newFixedThreadPool(amounts.length);
        List<Future<String>> results = new ArrayList<>();

        for (int i = 0; i < amounts.length; i++) {
            final int atm = i + 1;
            final BigDecimal amt = amounts[i];
            results.add(pool.submit(() -> {
                ready.countDown();
                go.await();                       // wait for the starting gun
                try {
                    BigDecimal newBal = service.withdraw(id, amt);
                    return "ATM " + atm + ": withdraw " + amt + " SUCCESS, balance " + newBal;
                } catch (AtmException e) {
                    return "ATM " + atm + ": withdraw " + amt + " FAILED - " + e.getMessage();
                }
            }));
        }

        ready.await();
        System.out.println("Both ATMs ready. Firing...");
        go.countDown();                           // release both at once

        for (Future<String> f : results) System.out.println(f.get());
        pool.shutdown();
        System.out.println("Final balance: " + service.refreshAccount(id).getBalance());
    }
}