const form = document.querySelector('#question-form');
const input = document.querySelector('#content');
const list = document.querySelector('#questions');
const statusBox = document.querySelector('#status');
const send = document.querySelector('#send');
const count = document.querySelector('#count');
const searchForm = document.querySelector('#search-form');
const keywordInput = document.querySelector('#keyword');
const tabs = document.querySelectorAll('.tab');

let allQuestions = [];   // 서버에서 받은 질문 목록
let currentFilter = 'all'; // 지금 선택된 탭: all, ai, wait

// ---------- 공통: 서버 요청 (기존 코드 그대로) ----------
async function request(url, options = {}) {
  const response = await fetch(url, options);
  const text = await response.text();
  let data;
  try { data = text ? JSON.parse(text) : null; }
  catch { throw new Error(`서버 응답을 읽을 수 없습니다. HTTP ${response.status}`); }
  if (!response.ok) throw new Error(data?.message || `HTTP ${response.status}`);
  return data;
}
function jsonOptions(method, content) {
  return { method, headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ content }) };
}

// 태그를 만들고 class와 글자를 한 번에 넣는 작은 도우미
function el(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

// AI가 근거를 하나도 못 찾았으면 "선배 답변 대기" 질문
function isWaiting(question) {
  return question.sources.length === 0;
}

// ---------- 질문 목록 ----------
async function loadQuestions() {
  const keyword = keywordInput.value.trim();
  const url = keyword ? `/api/questions?keyword=${encodeURIComponent(keyword)}` : '/api/questions';
  allQuestions = await request(url);
  allQuestions.reverse(); // 최신 질문이 위로
  renderQuestions();
}

// 탭에 맞게 걸러서 화면에 그림
// TODO: GET /api/questions/unanswered를 만들면 대기 탭은 그 API로 바꿔도 됨
function renderQuestions() {
  document.querySelector('#num-all').textContent = allQuestions.length;
  document.querySelector('#num-ai').textContent = allQuestions.filter(q => !isWaiting(q)).length;
  document.querySelector('#num-wait').textContent = allQuestions.filter(isWaiting).length;

  let shown = allQuestions;
  if (currentFilter === 'ai') shown = allQuestions.filter(q => !isWaiting(q));
  if (currentFilter === 'wait') shown = allQuestions.filter(isWaiting);

  list.replaceChildren();
  if (shown.length === 0) {
    list.append(el('li', 'empty', '아직 질문이 없어요. 첫 질문을 남겨보세요!'));
    return;
  }
  for (const question of shown) list.append(questionCard(question));
}

// 질문 하나를 카드로 만듦
function questionCard(question) {
  const card = el('li', 'card');
  const waiting = isWaiting(question);

  // 질문 + 수정/삭제
  const head = el('div', 'q-head');
  head.append(el('p', 'q-text', question.content));
  const tools = el('div', 'q-tools');
  const edit = el('button', '', '수정');
  const remove = el('button', 'del', '삭제');
  edit.addEventListener('click', () => editQuestion(question, edit));
  remove.addEventListener('click', () => deleteQuestion(question));
  tools.append(edit, remove);
  head.append(tools);
  card.append(head);

  // AI 답변 (근거가 없으면 대기 상태로 표시)
  if (waiting) {
    card.append(el('span', 'badge wait', '⏳ 선배 답변 대기'));
    card.append(el('p', 'answer wait', 'AI가 안내문에서 답을 찾지 못했어요. 아는 선배가 답해주세요!'));
  } else {
    card.append(el('span', 'badge ai', '🤖 AI 답변'));
    card.append(el('p', 'answer ai', question.answer));
    // 검색 근거는 접어둠
    const details = el('details');
    details.append(el('summary', '', `근거 ${question.sources.length}개 보기`));
    for (const s of question.sources) {
      details.append(el('div', 'source', `📄 ${s.title}\n${s.text}`));
    }
    card.append(details);
  }

  card.append(commentBox(question.id, card));
  return card;
}

async function editQuestion(question, button) {
  const content = prompt('수정할 질문 (1~200자)', question.content);
  if (content === null) return;
  if (!content.trim() || content.length > 200) {
    statusBox.textContent = '질문은 공백을 제외해 입력하고 200자 이내로 적어 주세요.';
    return;
  }
  button.disabled = true;
  statusBox.textContent = 'AI가 답변을 다시 만들고 있어요...';
  try {
    await request(`/api/questions/${question.id}`, jsonOptions('PUT', content));
    await loadQuestions();
    statusBox.textContent = '질문과 답변을 갱신했어요.';
  } catch (error) { statusBox.textContent = error.message; }
  finally { button.disabled = false; }
}

async function deleteQuestion(question) {
  if (!confirm('이 질문을 삭제할까요? 선배 답변도 함께 지워져요.')) return;
  try {
    await request(`/api/questions/${question.id}`, { method: 'DELETE' });
    await loadQuestions();
    statusBox.textContent = '삭제했어요.';
  } catch (error) { statusBox.textContent = error.message; }
}

// ---------- 선배 답변 (댓글 API 그대로 사용) ----------
function commentBox(questionId, card) {
  const box = el('section', 'seniors');
  box.setAttribute('aria-label', `#${questionId} 질문의 선배 답변`);
  const title = el('h3', '', '💬 선배 답변');
  const comments = el('ul', 'comments');
  const commentForm = el('form', 'comment-form');
  const commentInput = el('input');
  commentInput.maxLength = 100;
  commentInput.placeholder = '선배로서 답변 남기기 (1~100자)';
  const add = el('button', '', '답변 등록');
  add.type = 'submit';
  commentForm.append(commentInput, add);
  box.append(title, comments, commentForm);

  async function loadComments() {
    const found = await request(`/api/questions/${questionId}/comments`);
    comments.replaceChildren();
    if (found.length === 0) {
      comments.append(el('li', 'empty-comments', '아직 선배 답변이 없어요.'));
    }
    // adopted는 채택 API를 만든 뒤 서버가 보내주는 값. 아직 없으면 undefined라서 false처럼 동작함
    const hasAdopted = found.some(c => c.adopted);
    if (hasAdopted) {
      // 채택된 답변이 있으면 카드 위쪽 대기 배지를 "해결됨"으로 바꿈
      const badge = card.querySelector('.badge.wait');
      if (badge) { badge.className = 'badge done'; badge.textContent = '✅ 선배 답변으로 해결'; }
      const answer = card.querySelector('.answer.wait');
      if (answer) answer.textContent = 'AI는 몰랐지만 선배가 답해줬어요. 아래 채택된 답변을 확인하세요.';
    }
    for (const comment of found) comments.append(commentRow(comment, hasAdopted));
  }

  function commentRow(comment, hasAdopted) {
    const row = el('li', comment.adopted ? 'comment adopted' : 'comment');
    const meta = el('div', 'comment-meta');
    if (comment.adopted) meta.append(el('span', 'pick-label', '⭐ 채택된 답변'));
    // createdAt 예: 2026-11-30T10:15:00 → 2026-11-30 10:15
    meta.append(el('span', '', `익명 선배 · ${comment.createdAt.replace('T', ' ').slice(0, 16)}`));

    const actions = el('div', 'comment-actions');
    if (!hasAdopted) {
      const adopt = el('button', '', '채택');
      adopt.addEventListener('click', async () => {
        try {
          // 새로 만들 API: PATCH /api/comments/{id}/adopt
          await request(`/api/comments/${comment.id}/adopt`, { method: 'PATCH' });
          await loadComments();
          statusBox.textContent = '답변을 채택했어요.';
        } catch (error) { statusBox.textContent = `채택하지 못했어요. (${error.message})`; }
      });
      actions.append(adopt);
    }
    const removeComment = el('button', '', '삭제');
    removeComment.addEventListener('click', async () => {
      if (!confirm('이 답변을 삭제할까요?')) return;
      try {
        await request(`/api/comments/${comment.id}`, { method: 'DELETE' });
        await loadComments();
        statusBox.textContent = '답변을 삭제했어요.';
      } catch (error) { statusBox.textContent = error.message; }
    });
    actions.append(removeComment);
    meta.append(actions);

    row.append(meta, el('p', 'comment-body', comment.content));
    return row;
  }

  commentForm.addEventListener('submit', async event => {
    event.preventDefault();
    if (!commentInput.value.trim()) { statusBox.textContent = '답변을 입력해 주세요.'; return; }
    add.disabled = true;
    try {
      await request(`/api/questions/${questionId}/comments`, jsonOptions('POST', commentInput.value));
      commentInput.value = '';
      await loadComments();
      statusBox.textContent = '선배 답변을 등록했어요. 고마워요!';
    } catch (error) { statusBox.textContent = error.message; }
    finally { add.disabled = false; }
  });
  loadComments().catch(error => { comments.textContent = `답변을 불러오지 못했어요. ${error.message}`; });
  return box;
}

// ---------- 이벤트 ----------
input.addEventListener('input', () => { count.textContent = input.value.length; });

form.addEventListener('submit', async event => {
  event.preventDefault();
  if (!input.value.trim()) { statusBox.textContent = '질문을 입력해 주세요.'; return; }
  send.disabled = true;
  statusBox.textContent = '🤖 AI가 안내문을 찾아보는 중이에요...';
  try {
    const created = await request('/api/questions', jsonOptions('POST', input.value));
    input.value = '';
    count.textContent = 0;
    await loadQuestions();
    statusBox.textContent = isWaiting(created)
      ? 'AI가 모르는 질문이라 선배 답변 대기 목록에 올렸어요.'
      : 'AI가 답변했어요.';
  } catch (error) { statusBox.textContent = error.message; }
  finally { send.disabled = false; }
});

for (const tab of tabs) {
  tab.addEventListener('click', () => {
    for (const t of tabs) t.setAttribute('aria-selected', 'false');
    tab.setAttribute('aria-selected', 'true');
    currentFilter = tab.dataset.filter;
    renderQuestions();
  });
}

searchForm.addEventListener('submit', event => {
  event.preventDefault();
  loadQuestions().catch(error => { statusBox.textContent = error.message; });
});

loadQuestions().catch(error => { statusBox.textContent = error.message; });
