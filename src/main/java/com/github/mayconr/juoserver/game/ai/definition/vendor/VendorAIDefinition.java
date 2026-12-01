package com.github.mayconr.juoserver.game.ai.definition.vendor;

import com.github.mayconr.juoserver.game.ai.definition.shared.steps.SpeechFallbackStep;
import com.github.mayconr.juoserver.game.ai.definition.vendor.hawking.AdvertiseToPlayerStep;
import com.github.mayconr.juoserver.game.ai.definition.vendor.hawking.ApproachPlayerStep;
import com.github.mayconr.juoserver.game.ai.definition.vendor.hawking.DetectApproachingPlayerStep;
import com.github.mayconr.juoserver.game.ai.definition.vendor.hawking.EvaluateHawkingSociabilityStep;
import com.github.mayconr.juoserver.game.ai.definition.vendor.steps.MaintainCustomerFocusStep;
import com.github.mayconr.juoserver.game.ai.definition.vendor.steps.OfferVendorStockStep;
import com.github.mayconr.juoserver.game.ai.definition.vendor.steps.VendorStep;
import com.github.mayconr.juoserver.game.ai.definition.shared.steps.WanderStep;
import com.github.mayconr.juoserver.infrastructure.datafile.UOFileReader;
import com.github.mayconr.juoserver.infrastructure.flow.Flow;
import com.github.mayconr.juoserver.infrastructure.flow.FlowBuilder;
import com.github.mayconr.juoserver.infrastructure.flow.FlowFactory;

public class VendorAIDefinition {
    public static Flow<VendorAIContext> build(UOFileReader fileReader) {
        return FlowFactory.<VendorAIContext>builder()
                .appendGroup("vendor-purchase", vendorPurchase())
                .appendGroup("hawking", hawking(fileReader))
                .step(new WanderStep<>(2.0, 2),
                        context -> isAvailable(context) && context.hawking().nearbyPlayer() == null)
                .step(new SpeechFallbackStep<>())
                .build();
    }

    private static FlowBuilder<VendorAIContext> vendorPurchase() {
        return FlowFactory.<VendorAIContext>builder()
                .step(new MaintainCustomerFocusStep(),
                        context -> context.getStatus() == VendorBehaviorStatus.INTERACTING)
                .step(new VendorStep())
                .step(new OfferVendorStockStep());
    }

    /** Uses the vendor's sociability to decide whether to advertise and approach on each arrival. */
    private static FlowBuilder<VendorAIContext> hawking(UOFileReader fileReader) {
        return FlowFactory.<VendorAIContext>builder()
                .step(new DetectApproachingPlayerStep(), VendorAIDefinition::isAvailable)
                .step(new EvaluateHawkingSociabilityStep(),
                        context -> isAvailable(context) && context.hawking().shouldAdvertise())
                .step(new AdvertiseToPlayerStep(),
                        context -> isAvailable(context) && context.hawking().shouldAdvertise())
                .step(new ApproachPlayerStep(fileReader),
                        context -> isAvailable(context) && context.hawking().shouldApproach());
    }

    private static boolean isAvailable(VendorAIContext context) {
        return context.getStatus() == VendorBehaviorStatus.AVAILABLE;
    }
}
