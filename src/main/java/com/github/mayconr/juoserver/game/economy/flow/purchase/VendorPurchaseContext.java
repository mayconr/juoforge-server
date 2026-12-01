package com.github.mayconr.juoserver.game.economy.flow.purchase;

import com.github.mayconr.juoserver.game.mobile.shared.ValidateBackpackWeightContext;
import com.github.mayconr.juoserver.game.model.UOContainer;
import com.github.mayconr.juoserver.game.model.UOItem;
import com.github.mayconr.juoserver.game.model.UOMobile;
import com.github.mayconr.juoserver.game.model.UOPlayer;
import com.github.mayconr.juoserver.game.model.VendorSession;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractContext;
import com.github.mayconr.juoserver.network.packet.VendorBuyRequest;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@RequiredArgsConstructor
public class VendorPurchaseContext extends AbstractContext implements ValidateBackpackWeightContext {
    private final UOPlayer player;
    private final VendorBuyRequest request;
    private final VendorSession session;
    private final List<UOItem> items = new ArrayList<>();
    @Setter private List<PurchaseLine> lines = List.of();
    @Setter private int totalCost;
    @Setter private int totalWeight;
    @Setter private UOContainer backpack;

    @Override
    public UOMobile mobile() {
        return player;
    }

    @Override
    public int addedWeight() {
        return totalWeight;
    }
}
