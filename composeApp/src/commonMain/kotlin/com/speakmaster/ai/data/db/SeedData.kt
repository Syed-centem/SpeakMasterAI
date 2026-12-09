package com.speakmaster.ai.data.db

import com.speakmaster.ai.domain.model.*

object SeedData {
    fun allPhrases(): List<PhraseEntry> = SeedPhrasesPart1.all() + SeedPhrasesPart2.all()

    fun allInterviewQuestions(): List<InterviewQuestion> = SeedInterviewBank.all()

    fun defaultSchedules(): List<CallSchedule> = listOf(
        CallSchedule(
            title = "Daily English Speaking Lesson",
            hour = 7,
            minute = 30,
            daysMask = 127,
            durationMinutes = 15,
            personaMode = PersonaMode.ENGLISH_PROFESSOR,
            autoAnswer = true,
            enabled = true
        ),
        CallSchedule(
            title = "Common Phrases & Storytelling",
            hour = 13,
            minute = 30,
            daysMask = 127,
            durationMinutes = 15,
            personaMode = PersonaMode.ENGLISH_PROFESSOR,
            autoAnswer = false,
            enabled = true
        ),
        CallSchedule(
            title = "Java Full Stack & SDE Mock Interview",
            hour = 20,
            minute = 30,
            daysMask = 62, // Mon-Fri + Sat
            durationMinutes = 25,
            personaMode = PersonaMode.TECH_INTERVIEWER,
            autoAnswer = true,
            enabled = true
        )
    )

    fun defaultDailyKnowledge(): List<DailyKnowledgeItem> = listOf(
        DailyKnowledgeItem(
            dateKey = "2026-12-09",
            category = "Psychology",
            title = "The Spotlight Effect: Why Nobody Notices Your Mistakes as Much as You Think",
            storyText = "Psychologists at Cornell asked students to wear an embarrassing T-shirt into a crowded room and estimate how many people noticed it. The wearers guessed nearly 50%, yet fewer than 25% actually noticed. In spoken English, we often freeze because we feel a spotlight on every grammar slip—when in reality, listeners focus 90% on your warmth, clarity, and message.",
            vocabItems = listOf(
                VocabItem("Overestimate", "oh-ver-ES-tuh-mayt", "To think something is larger or more serious than it really is.", "We tend to overestimate how much strangers notice minor accents."),
                VocabItem("Self-conscious", "self-KON-shus", "Uncomfortably aware of yourself and how others see you.", "Stop feeling self-conscious about pausing to think."),
                VocabItem("Convey", "kun-VAY", "To communicate an idea or feeling clearly.", "Focus on conveying your core message warmly."),
                VocabItem("Resilience", "ri-ZIL-yuns", "The ability to recover quickly from small setbacks.", "True fluency comes from conversational resilience.")
            ),
            discussionPrompt = "Think of a time you held back from speaking because you feared making a mistake. How would you handle that moment differently today?"
        ),
        DailyKnowledgeItem(
            dateKey = "2026-12-08",
            category = "Technology",
            title = "How Submarine Fiber Cables Carry 99% of Global Internet Traffic",
            storyText = "Even in an era of satellites, almost every video call and API request crosses oceans through hair-thin glass fibers bundled inside garden-hose-sized cables resting miles deep on the ocean floor. Sharks rarely bite them—anchors and fishing trawlers cause most breaks—so specialized repair ships stay on 24/7 standby to splice broken light beams at sea.",
            vocabItems = listOf(
                VocabItem("Backbone", "BAK-bohn", "The essential supporting structure of a system.", "Subsea cables form the true backbone of cloud computing."),
                VocabItem("Redundancy", "ri-DUN-dun-see", "Extra backup paths so a system keeps working if one part fails.", "Global networks rely on multi-route redundancy."),
                VocabItem("Splice", "SPLYS", "To join two ends of cable or fiber seamlessly together.", "Engineers splice damaged glass fibers under microscopes at sea.")
            ),
            discussionPrompt = "If you had to explain how the internet crosses oceans to a 10-year-old in 30 seconds, how would you describe it?"
        ),
        DailyKnowledgeItem(
            dateKey = "2026-12-07",
            category = "Leadership",
            title = "Psychological Safety: Why the Best Teams Speak Up Early",
            storyText = "Google's multi-year Project Aristotle studied hundreds of engineering teams to discover why some outperformed others. Surprisingly, individual IQ mattered far less than 'psychological safety'—whether teammates felt safe admitting a mistake, asking a naive question, or challenging an idea without fear of embarrassment.",
            vocabItems = listOf(
                VocabItem("Candid", "KAN-did", "Truthful and straightforward in a respectful way.", "Great postmortems depend on candid feedback."),
                VocabItem("Blameless", "BLAYM-lus", "Focusing on fixing systems rather than punishing individuals.", "A blameless culture uncovers bugs twice as fast."),
                VocabItem("Speak up", "SPEEK up", "To express your honest opinion openly.", "Junior engineers spoke up as much as staff engineers.")
            ),
            discussionPrompt = "What makes you feel safe to speak openly in a team meeting or code review?"
        ),
        DailyKnowledgeItem(
            dateKey = "2026-12-06",
            category = "Science",
            title = "Why Spaced Repetition Beats Cramming by 300%",
            storyText = "German psychologist Hermann Ebbinghaus discovered the 'Forgetting Curve': we lose nearly 70% of new information within 24 hours unless we revisit it. When you recall a phrase right before you're about to forget it—at Day 1, Day 3, and Day 7—your brain physically strengthens the neural pathway.",
            vocabItems = listOf(
                VocabItem("Retention", "ri-TEN-shun", "The ability to keep and recall information over time.", "Active speaking boosts vocabulary retention dramatically."),
                VocabItem("Consolidate", "kun-SOL-i-dayt", "To combine and solidify memories into long-term knowledge.", "Sleep helps consolidate newly learned English phrases."),
                VocabItem("Retrieval", "ri-TREE-vul", "The act of pulling knowledge back out of memory.", "Retrieval practice turns passive words into active speech.")
            ),
            discussionPrompt = "Which new English phrase from this app do you want to intentionally drop into a conversation today?"
        )
    )

    val fluencyRoadmap: List<FluencyRoadmapStage> = listOf(
        FluencyRoadmapStage(
            stageNumber = 1,
            level = "Foundation (A2–B1)",
            title = "Break Translation Hesitation",
            focusSkills = listOf("Stop translating word-for-word", "Master present/past/future tense rhythm", "Replace 'um/uh' with calm pauses"),
            targetScore = 65,
            description = "Build comfort speaking in complete 2–3 sentence thoughts without freezing."
        ),
        FluencyRoadmapStage(
            stageNumber = 2,
            level = "Conversational (B1–B2)",
            title = "Natural Connectors & Everyday Ease",
            focusSkills = listOf("Use 50+ high-frequency bridges", "Polite opinions & small talk", "Clear word stress on multi-syllable words"),
            targetScore = 78,
            description = "Sound warm, spontaneous, and easy to follow in daily life and team standups."
        ),
        FluencyRoadmapStage(
            stageNumber = 3,
            level = "Professional (B2–C1)",
            title = "High-Stakes Tech & Leadership Fluency",
            focusSkills = listOf("Respectful disagreement", "Structured STAR storytelling", "Explaining Java & architecture trade-offs concisely"),
            targetScore = 88,
            description = "Lead meetings, persuade stakeholders, and ace senior engineering interviews."
        ),
        FluencyRoadmapStage(
            stageNumber = 4,
            level = "Global Mastery (C1–C2)",
            title = "Effortless Global Storytelling & Nuance",
            focusSkills = listOf("Idiomatic nuance & humor", "Executive brevity", "Expressive intonation & rhythm"),
            targetScore = 95,
            description = "Speak with unmistakable clarity, warmth, and executive presence anywhere in the world."
        )
    )

    val roleplayScenarios: List<RoleplayScenario> = listOf(
        RoleplayScenario(
            id = "foreign_client",
            title = "Foreign Client Discovery Call",
            setting = "Video call with a US/UK product VP evaluating your team's API redesign.",
            aiRole = "Jordan, VP of Product at a London fintech startup",
            userGoal = "Build quick rapport, clarify their latency pain points, and propose a realistic 2-week milestone.",
            starterLine = "Hi there! Thanks for jumping on—we're seeing 2-second checkout spikes in Europe. How would your team tackle that?"
        ),
        RoleplayScenario(
            id = "airport_cafe",
            title = "International Airport & Cafe",
            setting = "Transit at London Heathrow with a delayed flight and a quick coffee stop.",
            aiRole = "Friendly barista and gate agent",
            userGoal = "Order politely, ask for seat options smoothly, and make warm small talk.",
            starterLine = "Morning! Rough weather out there today—what can I get started for you?"
        ),
        RoleplayScenario(
            id = "tech_conference",
            title = "Tech Conference Networking",
            setting = "Coffee break right after a distributed systems keynote.",
            aiRole = "Staff Engineer from a cloud infrastructure company",
            userGoal = "Start a natural conversation, share your opinion on the talk, and describe what you build.",
            starterLine = "That keynote on virtual threads was wild! Are you running Java 21 in production yet?"
        ),
        RoleplayScenario(
            id = "salary_negotiation",
            title = "Offer & Salary Negotiation",
            setting = "Final compensation call with an Engineering Recruiter after passing all interviews.",
            aiRole = "Maya, Senior Technical Recruiter",
            userGoal = "Express enthusiasm, anchor your value calmly, and negotiate base + sign-on respectfully.",
            starterLine = "We're thrilled to extend an offer for the Java Full Stack SDE role! How are you feeling about the numbers we sent?"
        ),
        RoleplayScenario(
            id = "ceo_pitch",
            title = "Explaining a Project to a CEO",
            setting = "5-minute elevator update with a non-technical CEO.",
            aiRole = "Elena, Startup CEO",
            userGoal = "Skip jargon, explain business impact clearly, and highlight next risks calmly.",
            starterLine = "I've got five minutes before the board call—how is the platform migration actually going for customers?"
        )
    )

    val pronunciationDrillWords: List<PhoneticBreakdown> = listOf(
        PhoneticBreakdown("Architecture", "AR-ki-tek-chur", "Stress syllable 1 (AR); 'ch' sounds like 'k', ending like 'chur'.", 90),
        PhoneticBreakdown("Schedule", "SKED-jool", "US: SKED-jool (hard 'k'); UK: SHED-yool. Keep 'jool' smooth.", 88),
        PhoneticBreakdown("Hierarchy", "HY-uh-rar-kee", "Four clean syllables; main stress on HY, 'ch' is hard 'k'.", 85),
        PhoneticBreakdown("Asynchronous", "ay-SING-kruh-nus", "Stress SING; 'ch' is 'k', final '-nous' is soft 'nus'.", 84),
        PhoneticBreakdown("Serialization", "seer-ee-uh-ly-ZAY-shun", "Primary stress on ZAY; keep middle syllables light and quick.", 82),
        PhoneticBreakdown("Algorithm", "AL-guh-ri-thum", "Stress AL; soft voiced 'th' like in 'this', not 't'.", 89),
        PhoneticBreakdown("Entrepreneur", "on-truh-pruh-NUR", "Final syllable NUR carries the main stress!", 80),
        PhoneticBreakdown("Colleague", "KOL-eeg", "Stress KOL; silent '-ue' at the end, clean long 'ee'.", 91),
        PhoneticBreakdown("Vulnerable", "VUL-ner-uh-bul", "Pronounce the 'l' in VUL clearly; don't drop it.", 83),
        PhoneticBreakdown("Specifically", "spuh-SIF-ik-lee", "Start cleanly with 'spuh-', not 'es-puh-'; stress SIF.", 87)
    )

    val shadowingSentences: List<String> = listOf(
        "To be completely honest, switching to an event-driven architecture cut our latency in half.",
        "I see where you're coming from, though I think we should benchmark both options first.",
        "That's a great question—let me break my answer down into two clear parts.",
        "Long story short, adding a composite index turned a four-second query into twelve milliseconds.",
        "Before we wrap up today, let's make sure everyone is aligned on Friday's deliverables."
    )
}
