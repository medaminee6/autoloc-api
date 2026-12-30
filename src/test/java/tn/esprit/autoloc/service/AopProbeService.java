package tn.esprit.autoloc.service;

import java.io.IOException;

/** Bean de test uniquement : aucun endpoint ni ralentissement en production. */
public class AopProbeService {
    private int invocations;

    public Object echo(Object value) {
        invocations++;
        return value;
    }

    public String slowOperation() throws InterruptedException {
        Thread.sleep(1100);
        return "operation lente terminee";
    }

    public void operationWithoutResult() {
        invocations++;
    }

    public void checkedFailure(IOException exception) throws IOException {
        throw exception;
    }

    public int invocationCount() {
        return invocations;
    }
}
