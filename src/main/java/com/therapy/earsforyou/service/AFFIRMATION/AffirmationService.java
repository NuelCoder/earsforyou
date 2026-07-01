package com.therapy.earsforyou.service.AFFIRMATION;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class AffirmationService {

    private final List<String> affirmations = List.of(
            "You are allowed to rest without feeling guilty.",
            "Even on difficult days, your presence matters.",
            "Your worth is not measured by your productivity",
            "Take things one moment at a time. That is enough.",
            "You’ve survived every hard day so far, and that strength is still within you",
            "It’s okay to outgrow versions of yourself that no longer fit",
            "You deserve kindness from others and from yourself.",
            "Peace begins when you stop being so hard on yourself.",
            "You are learning, healing, and growing all at once.",
            "A slow day does not mean a failed day.",
            "Your thoughts may be loud, but they do not define you.",
            "There is strength in asking for help when you need it.",
            "You are becoming someone you will be proud of.",
            "Some days the bravest thing you can do is simply keep going.",
            "Your journey is your own. There is no need to rush it.",
            "You are more capable than your fears want you to believe.",
            "The fact that you’re trying already says a lot about your strength.",
            "Not every storm comes to break you. Some come to clear your path.",
            "Be patient with yourself. Healing takes time.",
            "Your future self will thank you for not giving up today.",
            "You don’t need to earn rest, love, or care.",
            "Every new day is another chance to begin again.",
            "You are still growing, even when it feels invisible.",
            "Your heart has carried you through so much already.",
            "It’s okay if all you did today was make it through.",
            "You can be a work in progress and still deserve happiness.",
            "The little things you do for yourself matter more than you think.",
            "You are not behind in life. You are moving at your own pace.",
            "Let today be softer than yesterday.",
            "There is hope in every small step forward."
    );

    public String getDailyAffirmations(){
        int randomIndex = new Random().nextInt(affirmations.size());
        return affirmations.get(randomIndex);
    }
}
