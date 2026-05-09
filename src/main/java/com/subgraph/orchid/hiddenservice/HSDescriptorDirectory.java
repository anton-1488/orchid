package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.router.Router;

public class HSDescriptorDirectory {

    private final HexDigest descriptorId;
    private final Router directory;

    HSDescriptorDirectory(HexDigest descriptorId, Router directory) {
        this.descriptorId = descriptorId;
        this.directory = directory;
    }

    Router getDirectory() {
        return directory;
    }

    HexDigest getDescriptorId() {
        return descriptorId;
    }

    public String toString() {
        return descriptorId + " : " + directory;
    }

}
