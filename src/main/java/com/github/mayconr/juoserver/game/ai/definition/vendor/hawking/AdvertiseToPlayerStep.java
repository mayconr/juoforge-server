package com.github.mayconr.juoserver.game.ai.definition.vendor.hawking;

import com.github.mayconr.juoserver.game.ai.actions.SpeechAction;
import com.github.mayconr.juoserver.game.ai.definition.vendor.VendorAIContext;
import com.github.mayconr.juoserver.game.messaging.LocalizationKey;
import com.github.mayconr.juoserver.game.model.event.message.MessageContent;
import com.github.mayconr.juoserver.infrastructure.flow.AbstractFlowStep;
import com.github.mayconr.juoserver.infrastructure.flow.StepResult;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Says one of the profile's {@code hawkingMessages}, picked at random, to the player that
 * approached. Keys in braces are localized for the player; other entries are sent as written.
 */
public final class AdvertiseToPlayerStep extends AbstractFlowStep<VendorAIContext> {
    private final RandomGenerator random;

    public AdvertiseToPlayerStep() {
        this(RandomGenerator.getDefault());
    }

    public AdvertiseToPlayerStep(RandomGenerator random) {
        super("AdvertiseToPlayerStep");
        this.random = random;
    }

    @Override
    public StepResult execute(VendorAIContext context) {
        var hawking = context.hawking();
        var messages = hawking.hawkingMessages();
        hawking.markAdvertised();
        if (messages.isEmpty()) {
            return StepResult.skip();
        }
        context.enqueueAction(new SpeechAction(context.npc(), hawking.nearbyPlayer(), pick(messages)));
        return StepResult.success();
    }

    private MessageContent pick(List<String> messages) {
        var message = messages.get(random.nextInt(messages.size()));
        return LocalizationKey.isLocalizationKey(message)
                ? MessageContent.localized(LocalizationKey.extractKey(message))
                : MessageContent.plain(message);
    }
}
