// English text is keyed by the original story IDs. Branches, evidence flags,
// thresholds and companion outcomes always come from narrative.json.
window.EscapeEnglish = (() => {
  const chapters = {
    chapter1: 'The school corridor',
    chapter2: 'A post on LinkUp',
    interlude: 'The evidence file',
    chapter3: 'Back in class',
  };

  const scenes = {
    c1_s1: 'It’s Monday morning. A group of older students shove your classmate Pedro against a locker. Everyone else keeps walking.',
    c1_s2_defend: 'The group backs away, glaring at you. Pedro lets out a breath and thanks you. By the locker you spot a folded note that fell out of someone’s pocket.',
    c1_s2_support: 'Pedro’s backpack is torn. You sit with him and listen. “Thanks for staying,” he says. “But they’ll be back tomorrow.”',
    c1_s2_report: 'Your teacher writes down what happened and promises to look into it. Pedro is safe for now. You leave the office with a copy of the report.',
    c1_s2_ignore: 'You turn the corner. Their laughter echoes down the corridor. You keep thinking about it all morning. Pedro misses the next class.',
    chapter2_start: 'That afternoon, a video of Pedro turns up on LinkUp. Someone filmed him to embarrass him. Hundreds of people have already joined in, mocking him in the comments.',
    c2_s2_defend: 'Other classmates follow your lead. The moderators take the video down. A message from Pedro pops up on your phone. “Thanks for speaking up.”',
    c2_s2_support: 'It takes Pedro a while to reply. “Thanks for checking in. I’m OK.” The video is still there, but now he knows someone is on his side.',
    c2_s2_report: 'The adult you tell contacts the school. Staff send a formal notice to LinkUp. Hours later, the video comes down. Pedro is relieved you told someone.',
    c2_s2_ignore: 'The video keeps spreading overnight. The next morning, Pedro’s seat is empty.',
    puzzle_dossie: 'You’re outside the school office. Which records could help someone check what happened? Separate what you can document from guesses or rumours. You can still ask for help without evidence.',
    chapter3_start: 'Pedro is back at school the following week. During a group project, the same students shut him out. They laugh at his ideas and talk over him.',
    c3_end_defend: 'Everyone goes quiet. Pedro explains his idea and the group decides to use it. At the end of class, he smiles for the first time in weeks.',
    c3_end_support: 'Pedro thanks you. He knows you’re on his side. Things haven’t changed for him in the group yet, but he’s glad you noticed.',
    c3_end_report: 'The teacher steps in quietly. Over the next few weeks, the group changes how they treat Pedro. He may never know you spoke up.',
    c3_end_ignore: 'Pedro leaves the group and finishes the project on his own. Over the next few months, he starts missing more classes.',
  };

  const actions = {
    c1_s1_defend: 'Speak up. “Stop. Leave him alone.”',
    c1_s1_support: 'Wait for them to leave, then check on Pedro.',
    c1_s1_report: 'Go to the school office and tell a teacher.',
    c1_s1_ignore: 'Keep walking with everyone else.',
    c1_s2d_next: 'Pick up the note and carry on.',
    c1_s2s_next: 'Offer to go to the school office together.',
    c1_s2r_next: 'Take the copy with you.',
    c1_s2i_next: 'Continue to the afternoon.',
    c2_s1_defend: 'Report the post and leave a comment supporting Pedro.',
    c2_s1_support: 'Message Pedro privately to ask how he’s doing.',
    c2_s1_report: 'Show the post to an adult you trust.',
    c2_s1_ignore: 'Close the app and stay out of it.',
    c3_s1_defend: 'Speak up. “Pedro’s idea makes sense. Let’s use it.”',
    c3_s1_support: 'Tell Pedro after class that you liked his idea.',
    c3_s1_report: 'Ask to speak to the teacher after class.',
    c3_s1_ignore: 'Focus on your own work and say nothing.',
  };

  const evidence = {
    ev_papel: 'The folded note with Pedro’s timetable and three names.',
    ev_olhares: '“They gave me a nasty look when I stepped in.”',
    ev_mochila: 'A dated photo of Pedro’s torn backpack taken that day.',
    ev_abalado: '“Pedro seemed upset when we spoke.”',
    ev_registo: 'A signed and dated copy of the teacher’s incident report.',
    ev_promessa: '“The teacher promised to investigate.”',
    ev_risos: '“I heard laughter after I turned the corner.”',
    ev_sensacao: '“I had a feeling something was wrong.”',
    ev_captura: 'A screenshot of the LinkUp post with the account name and time.',
    ev_gostos: '“Several classmates liked my comment.”',
    ev_conversa: 'Pedro’s time-stamped messages describing what happened.',
    ev_bem: '“Pedro said he was OK.”',
    ev_notificacao: 'The school’s receipt for the formal notice sent to LinkUp.',
    ev_demora: '“It took hours for the video to come down.”',
    ev_partilhas: '“I heard the video was shared a lot overnight.”',
    ev_faltou: '“I didn’t see Pedro at school the next day.”',
    ev_toda_gente: '“Everyone knows that group does this.”',
    ev_inveja: '“I think they’re jealous of Pedro.”',
    ev_rita: 'Rita’s signed, dated account of what she saw in the corridor.',
  };

  const approaches = {
    PRESSURE: '“I need that page right now.”',
    REASSURE: '“It’s OK to be scared. Take your time.”',
    TOGETHER: '“Let’s go in together. I’ll stay with you.”',
  };

  const replies = {
    WILLING: {
      PRESSURE: 'Rita grips her notebook. “I want to help, but you don’t have to talk to me like that.”',
      REASSURE: '“Thanks for understanding. I wrote it all down that day.” Rita hands you the signed page. “I can confirm what I saw.”',
      TOGETHER: '“If we go together, I can do it.” Rita opens her notebook and hands you her signed account.',
    },
    HESITANT: {
      PRESSURE: 'Rita steps back. “I’m scared they’ll come after me next. You’re making it worse.” She puts the notebook away and leaves.',
      REASSURE: '“Thanks for understanding.” Rita glances at the door. She still doesn’t want to face this alone.',
      TOGETHER: '“You’ll really come in with me?” You nod. Rita hands you a page. “I wrote it all down that day. Let’s go.”',
    },
    REFUSES: {
      PRESSURE: '“You can’t make me.” Rita snaps her notebook shut. “You were there too. You chose to walk away.”',
      REASSURE: 'Rita looks away. “I didn’t do anything either. I’m not ready to be the only one to speak up.”',
      TOGETHER: 'Rita puts her notebook away. “I wish we’d done that earlier. I’m still scared I’ll end up in there on my own.”',
    },
  };

  const outcomes = {
    FORTE: 'The coordinator looks through your file. “I can follow this up.” She starts checking the details against the school’s records.',
    FRACA: 'The coordinator takes notes, then pauses. “Which parts could someone else verify?” She has a starting point, but there are still gaps.',
    NENHUMA: 'The coordinator listens and agrees to keep an eye out. You have nothing concrete to show her today. Together you talk about who else might have seen what happened.',
  };

  function translate(story) {
    for (const chapter of story.chapters) {
      chapter.title = chapters[chapter.id];
      for (const scene of chapter.scenes) {
        scene.chapterId = chapter.id;
        scene.text = scenes[scene.id];
        for (const choice of scene.choices) {
          choice.text = choice.value === 'CONTINUE'
            ? (choice.next === 'GAME_END' ? 'See your ending' : actions[choice.id] || 'Continue')
            : actions[choice.id];
        }
        for (const item of scene.evidence || scene.universalEvidence || []) {
          item.text = evidence[item.id];
        }
        if (scene.textVariants) {
          scene.textVariants.FORTE = 'The school has already briefed the teacher. The adults meet with the group and contact their families. Over the next few weeks, Pedro notices a real change.';
          scene.textVariants.FRACA = scene.text;
          scene.textVariants.NENHUMA = 'The teacher gives the group a general warning. Things improve for a few days. Then it starts again, this time when no one else is watching.';
        }
        if (!scene.companion) continue;
        scene.submitLabel = 'Enter the office';
        for (const [key, outcome] of Object.entries(scene.outcomes)) {
          outcome.text = outcomes[key];
        }
        const witness = scene.companion;
        witness.intro = 'Rita saw what happened. She’s holding a notebook. What do you say?';
        witness.evidence.text = evidence[witness.evidence.id];
        witness.responses.already = 'Rita has made her decision.';
        for (const approach of witness.approaches) {
          approach.label = approaches[approach.id];
          for (const [state, messages] of Object.entries(replies)) {
            witness.responses[state][approach.id].text = messages[approach.id];
          }
        }
      }
    }
  }

  // Mirror the Java services for the in-memory demo only.
  function points(choice) {
    return ({ DEFEND: 3, SUPPORT: 2, REPORT: 1 })[choice] ?? 0;
  }

  function ending(score) {
    return score >= 7 ? 'POSITIVE' : score >= 3 ? 'NEUTRAL' : 'NEGATIVE';
  }

  return { translate, points, ending };
})();
