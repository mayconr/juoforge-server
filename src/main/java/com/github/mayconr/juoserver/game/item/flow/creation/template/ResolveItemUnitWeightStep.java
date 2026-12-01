package com.github.mayconr.juoserver.game.item.flow.creation.template;

import com.github.mayconr.juoserver.game.item.flow.creation.ItemCreationContext;
import com.github.mayconr.juoserver.game.item.template.ItemUnitWeightResolver;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

/** Resolves the unit weight of the item being created, from its template or from the client tiledata. */
public class ResolveItemUnitWeightStep extends AbstractFlowStep<ItemCreationContext> {

    private final ItemUnitWeightResolver weights;

    public ResolveItemUnitWeightStep(ItemUnitWeightResolver weights) {
        super("resolve-item-unit-weight");
        this.weights = weights;
    }

    @Override
    public StepResult execute(ItemCreationContext context) {
        var template = context.getTemplate();
        if (template == null) {
            return StepResult.failure("template is null");
        }
        context.setUnitWeight(weights.resolve(template));
        return StepResult.success();
    }
}
