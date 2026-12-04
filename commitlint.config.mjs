// Regras de commit do Denguard (Conventional Commits 1.0).
// Descrição em português, imperativo, minúsculas, sem ponto final, até 72 caracteres.

// Trailers e textos de ferramentas de IA não entram no histórico.
const AI_MARKS = [/^co-authored-by:.*(claude|anthropic|copilot|chatgpt|openai|cursor|gemini)/im, /generated with/i];

export default {
  extends: ['@commitlint/config-conventional'],
  plugins: [
    {
      rules: {
        'no-ai-marks': ({ raw }) => {
          const found = AI_MARKS.some((pattern) => pattern.test(raw ?? ''));
          return [!found, 'remova marcas de IA (Co-Authored-By de assistente, "Generated with")'];
        },
      },
    },
  ],
  rules: {
    'type-enum': [2, 'always', ['feat', 'fix', 'test', 'refactor', 'docs', 'build', 'ci', 'chore', 'perf', 'style']],
    'scope-enum': [2, 'always', ['backend', 'frontend', 'android', 'ai-agent', 'api', 'db', 'ci', 'repo']],
    'scope-empty': [2, 'never'],
    'header-max-length': [2, 'always', 72],
    'subject-full-stop': [2, 'never', '.'],
    'no-ai-marks': [2, 'always'],
  },
};
