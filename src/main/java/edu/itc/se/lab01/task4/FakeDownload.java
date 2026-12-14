
package edu.itc.se.lab01.task4;

import java.io.IOException;
import java.util.concurrent.Callable;

public class FakeDownload implements Callable<String> {

    private final String url;
    private final int downloadId;

    public FakeDownload(String url, int downloadId) {
        this.url = url;
        this.downloadId = downloadId;
    }

    @Override
    public String call() throws Exception {

        if (downloadId % 50 == 0) {
            throw new IOException("boom");
        }

        if (downloadId == 1) {
            Thread.sleep(5000);
        } else {
            Thread.sleep(200);
        }

        return url + " -> " + url.length();
    }
}
