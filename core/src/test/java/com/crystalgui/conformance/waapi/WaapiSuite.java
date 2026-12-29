package com.crystalgui.conformance.waapi;

import java.util.List;

import com.crystalgui.conformance.Score;

/** The rewritten pages, played into a score. */
public final class WaapiSuite {

    private WaapiSuite() {
    }

    public static void play(Score score) {
        List<WaapiPage> pages = List.of(new PlayStates(), new CancelingAnAnimation(), new FinishingAnAnimation(),
                new PlayingAnAnimation(), new PausingAnAnimation(), new ReversingAnAnimation(), new SettingTheCurrentTime(), new SettingThePlaybackRate(),
                new TheCurrentTime(), new UpdatingTheFinishedState(), new RespondsToFontSizeChanges(), new RespondsToLengthChanges(), new RespondsToColorChanges(), new VisibilityAnimations(), new DiscreteAnimations(), new IterationComposite(), new ReplacedAnimations(), new EffectComposition(), new Clamping(), new ApplyingTheCompositedResult(), new ApplyingInterpolatedTransform(), new ComputedKeyframesShorthands(), new BackgroundShorthand(), new KeyframeExceptions(), new TransformedDistance(), new StepEasingReversed(), new OverlappingKeyframes(), new IntervalDistance(), new EasingWithoutProperty(), new EffectValueContextFilling(), new EffectValueContext(), new AnimatableAnimate(), new KeyframeEffectGetKeyframes(), new ProcessingEasings(), new ProcessingAKeyframesArgument(), new KeyframeEffectSetKeyframes(), new KeyframeEffectConstructor(), new AnimationPlaybackEventConstructor(), new DocumentTimelineStyleChangeEvents(), new DocumentTimelineProperty(), new DocumentTimelineDuration(), new DocumentTimelineConstructor(), new DocumentGetAnimations(), new AnimatableGetAnimations(), new KeyframeEffectCopyConstructor(), new KeyframeEffectTarget(), new KeyframeEffectIterationComposite(), new KeyframeEffectComposite(), new CommitStyles(), new UpdateAndSendEvents(), new UpdateAndSendEventsReplacement(), new Timelines(), new DocumentTimelines(), new UpdateTiming(), new GetComputedTiming(), new TransformedProgress(), new PhasesAndStates(), new LocalTime(), new ActiveTime(), new SimpleIterationProgress(), new CurrentIteration(), new OverallProgress(), new StartTimeInterface(), new ReadyInterface(), new PlayInterface(), new PendingInterface(), new PauseInterface(), new Persist(), new OnRemove(), new OnFinish(), new OnCancel(), new IdInterface(), new Finished(), new EffectInterface(), new Constructor(), new CancelInterface(), new CancelEventOnElementRemoval(), new FinishPromiseAfterReverseDelay(), new SeamlesslyUpdatingThePlaybackRate(), new SettingTheTimeline(), new SettingTheTargetEffect(), new SettingTheStartTime());
        for (WaapiPage page : pages) {
            page.leftOut.forEach(each -> score.leaveOut(each));
            for (WaapiPage.Case each : page.cases) {
                score.check(page.path, each.name(), () -> {
                    page.fresh();
                    try {
                        each.body().run();
                        return null;
                    } catch (AssertionError e) {
                        return String.valueOf(e.getMessage());
                    }
                });
            }
        }
    }
}
