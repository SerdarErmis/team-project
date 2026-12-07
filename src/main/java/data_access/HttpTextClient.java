package data_access;

import java.io.IOException;
import java.net.URI;

public interface HttpTextClient {

    String get(URI uri)
            throws IOException, InterruptedException;
}
