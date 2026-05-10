package com.subgraph.orchid.hiddenservice;

import com.subgraph.orchid.crypto.TorRandom;
import com.subgraph.orchid.data.HexDigest;
import com.subgraph.orchid.directory.Directory;
import com.subgraph.orchid.document.ConsensusDocument;
import com.subgraph.orchid.router.Router;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class HSDirectories {
    private final static int DIR_CLUSTER_SZ = 3;
    private final Directory directory;
    private final List<Router> hsDirectories;
    private ConsensusDocument currentConsensus;

    public HSDirectories(Directory directory) {
        this.directory = directory;
        this.hsDirectories = new ArrayList<>();
    }

    public List<HSDescriptorDirectory> getDirectoriesForHiddenService(@NotNull HiddenService hs) {
        List<HSDescriptorDirectory> dirs = new ArrayList<>(2 * DIR_CLUSTER_SZ);
        for (HexDigest id : hs.getAllCurrentDescriptorIds()) {
            for (Router r : getDirectoriesForDescriptorId(id)) {
                dirs.add(new HSDescriptorDirectory(id, r));
            }
        }
        return dirs;
    }

    private @NotNull List<Router> getDirectoriesForDescriptorId(@NotNull HexDigest descriptorId) {
        String hexId = descriptorId.toString();
        refreshFromDirectory();
        int idx = getIndexForDescriptorId(hexId);
        return selectDirectoriesAtIndex(idx);
    }

    private int getIndexForDescriptorId(String hexId) {
        for (int i = 0; i < hsDirectories.size(); i++) {
            String routerId = getHexIdForIndex(i);
            if (routerId.compareTo(hexId) > 0) {
                return i;
            }
        }
        return 0;
    }

    private String getHexIdForIndex(int idx) {
        final Router r = hsDirectories.get(idx);
        return r.getIdentityHash().toString();
    }

    private @NotNull List<Router> selectDirectoriesAtIndex(int idx) {
        if (idx < 0 || idx >= hsDirectories.size()) {
            throw new IllegalArgumentException("idx = " + idx);
        }
        if (hsDirectories.size() < DIR_CLUSTER_SZ) {
            throw new IllegalStateException();
        }

        List<Router> dirs = new ArrayList<>(DIR_CLUSTER_SZ);
        for (int i = 0; i < DIR_CLUSTER_SZ; i++) {
            dirs.add(hsDirectories.get(idx));
            idx += 1;
            if (idx == hsDirectories.size()) {
                idx = 0;
            }
        }
        randomShuffle(dirs);
        return dirs;
    }

    private void refreshFromDirectory() {
        ConsensusDocument consensus = directory.getCurrentConsensusDocument();
        if (currentConsensus == consensus) {
            return;
        }
        currentConsensus = consensus;
        hsDirectories.clear();
        for (Router r : directory.getAllRouters()) {
            if (r.isHSDirectory()) {
                hsDirectories.add(r);
            }
        }

        hsDirectories.sort((r1, r2) -> {
            final String s1 = r1.getIdentityHash().toString();
            final String s2 = r2.getIdentityHash().toString();
            return s1.compareTo(s2);
        });
    }

    private void randomShuffle(@NotNull List<Router> dirs) {
        for (int i = 0; i < dirs.size(); i++) {
            swap(dirs, i, TorRandom.nextInt(dirs.size()));
        }
    }

    private void swap(List<Router> dirs, int idx1, int idx2) {
        if (idx1 != idx2) {
            final Router r1 = dirs.get(idx1);
            final Router r2 = dirs.get(idx2);
            dirs.set(idx1, r2);
            dirs.set(idx2, r1);
        }
    }
}