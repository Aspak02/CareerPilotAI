import { ApiError } from '../../utils/apiError.js';
import { sendSuccess } from '../../utils/response.js';
import { generateValidatedJson } from '../ai/geminiClient.js';
import {
  buildEvaluationPrompt,
  buildQuestionGenerationPrompt,
  generatedQuestionsOutputSchema,
  getCuratedFallbackQuestions,
  INTERVIEW_EVAL_SYSTEM_INSTRUCTION,
  INTERVIEW_QUESTIONS_SYSTEM_INSTRUCTION,
  interviewEvaluationOutputSchema
} from './interviews.schemas.js';

export function createInterviewsController({ interviewsRepository, geminiService }) {
  return {
    async createSession(req, res) {
      const { roleCategory, difficulty, questionCount } = req.body;
      let questions;
      let questionSource = 'curated_fallback';

      if (geminiService?.isConfigured()) {
        try {
          const generated = await generateValidatedJson({
            generateText: ({ systemInstruction, userContent }) =>
              geminiService.generateText({ systemInstruction, userContent }),
            systemInstruction: INTERVIEW_QUESTIONS_SYSTEM_INSTRUCTION,
            userContent: buildQuestionGenerationPrompt({ roleCategory, difficulty, questionCount }),
            schema: generatedQuestionsOutputSchema,
            maxRetries: 1
          });
          questions = generated.questions.slice(0, questionCount);
          questionSource = 'gemini';
        } catch {
          questions = getCuratedFallbackQuestions({ roleCategory, questionCount });
        }
      } else {
        questions = getCuratedFallbackQuestions({ roleCategory, questionCount });
      }

      const session = await interviewsRepository.createSession({
        firebaseUid: req.auth.uid,
        email: req.auth.email,
        displayName: req.auth.name,
        roleCategory,
        difficulty,
        questions
      });

      return sendSuccess(res, { session, questionSource }, 201);
    },

    async listMine(req, res) {
      const items = await interviewsRepository.listMine({ firebaseUid: req.auth.uid });
      return sendSuccess(res, { items });
    },

    async submitAnswer(req, res) {
      const { questionId, answerText } = req.body;
      const session = await interviewsRepository.saveAnswer({
        firebaseUid: req.auth.uid,
        id: req.params.id,
        questionId,
        answerText
      });
      if (!session) {
        throw ApiError.notFound('Interview session not found.');
      }
      return sendSuccess(res, { session });
    },

    async evaluateSession(req, res) {
      const existing = await interviewsRepository.findOwnedSession({
        firebaseUid: req.auth.uid,
        id: req.params.id
      });
      if (!existing) {
        throw ApiError.notFound('Interview session not found.');
      }
      if (!existing.answers || existing.answers.length === 0) {
        throw ApiError.badRequest('Submit at least one typed answer before requesting evaluation.');
      }

      const evaluation = await generateValidatedJson({
        generateText: ({ systemInstruction, userContent }) =>
          geminiService.generateText({ systemInstruction, userContent }),
        systemInstruction: INTERVIEW_EVAL_SYSTEM_INSTRUCTION,
        userContent: buildEvaluationPrompt({
          roleCategory: existing.roleCategory,
          difficulty: existing.difficulty,
          questions: existing.questions,
          answers: existing.answers
        }),
        schema: interviewEvaluationOutputSchema,
        maxRetries: 1
      });

      const session = await interviewsRepository.saveEvaluation({
        firebaseUid: req.auth.uid,
        id: req.params.id,
        evaluation
      });

      return sendSuccess(res, { session });
    }
  };
}

