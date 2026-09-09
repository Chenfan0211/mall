package com.mall.api.wms.dto;

public interface WmsSnapshotAware {

    Long getId();

    WmsBusinessSnapshotDTO getSnapshot();

    void setSnapshot(WmsBusinessSnapshotDTO snapshot);
}
