package example.plovdev.orchid;

import com.subgraph.orchid.TorClient;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.println("Hello, orchid!");
        TorClient client = new TorClient();
        client.start();
        client.waitUntilReady();
    }
}