package com.subgraph.orchid.bridge;

import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.router.Router;
import com.subgraph.orchid.router.RouterDescriptor;

public interface BridgeRouter extends Router {
    HexDigest getIdentity();

    void setIdentity(HexDigest identity);

    RouterDescriptor getDescriptor();

    void setDescriptor(RouterDescriptor descriptor);
}