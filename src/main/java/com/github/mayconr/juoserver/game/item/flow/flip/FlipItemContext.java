package com.github.mayconr.juoserver.game.item.flow.flip;

import com.github.mayconr.juoserver.game.model.UOContainer;
import com.github.mayconr.juoserver.game.model.UOItem;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractSyncFlowContext;
import lombok.Getter;

import java.util.Objects;
import java.util.function.IntConsumer;

/** State of a flip: the item and, when it is inside one, the container to refresh. */
public final class FlipItemContext extends AbstractSyncFlowContext<Void> {
    @Getter
    private final UOItem item;
    private final IntConsumer updateModel;
    private UOContainer container;

    public FlipItemContext(UOItem item, IntConsumer updateModel) {
        this.item = Objects.requireNonNull(item, "Item is required");
        this.updateModel = Objects.requireNonNull(updateModel, "Model update is required");
    }

    void updateModel(int modelId) {
        updateModel.accept(modelId);
    }

    UOContainer getContainer() {
        return container;
    }

    void resolveContainer(UOContainer container) {
        this.container = container;
    }
}
