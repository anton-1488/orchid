package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.router.Router;

public record HSDescriptorDirectory(HexDigest descriptorId, Router directory) {
}