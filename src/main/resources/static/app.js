'use strict';

const TOKEN_KEY = 'todo_token';

const state = {
    token: sessionStorage.getItem(TOKEN_KEY),
    user: null,
    todos: []
};

const dom = {
    authView: document.getElementById('auth-view'),
    appView: document.getElementById('app-view'),
    userBar: document.getElementById('user-bar'),
    currentUser: document.getElementById('current-user'),
    logoutButton: document.getElementById('logout-button'),
    globalMessage: document.getElementById('global-message'),
    loginTab: document.getElementById('login-tab'),
    registerTab: document.getElementById('register-tab'),
    loginForm: document.getElementById('login-form'),
    registerForm: document.getElementById('register-form'),
    loginUsername: document.getElementById('login-username'),
    loginPassword: document.getElementById('login-password'),
    registerUsername: document.getElementById('register-username'),
    registerPassword: document.getElementById('register-password'),
    registerPasswordConfirm: document.getElementById('register-password-confirm'),
    registerNickname: document.getElementById('register-nickname'),
    loginSubmit: document.getElementById('login-submit'),
    registerSubmit: document.getElementById('register-submit'),
    profileId: document.getElementById('profile-id'),
    profileUsername: document.getElementById('profile-username'),
    profileNickname: document.getElementById('profile-nickname'),
    nicknameForm: document.getElementById('nickname-form'),
    nicknameInput: document.getElementById('nickname-input'),
    nicknameSubmit: document.getElementById('nickname-submit'),
    passwordForm: document.getElementById('password-form'),
    oldPassword: document.getElementById('old-password'),
    newPassword: document.getElementById('new-password'),
    newPasswordConfirm: document.getElementById('new-password-confirm'),
    passwordSubmit: document.getElementById('password-submit'),
    todoCreateForm: document.getElementById('todo-create-form'),
    todoTitle: document.getElementById('todo-title'),
    todoDescription: document.getElementById('todo-description'),
    todoCreateSubmit: document.getElementById('todo-create-submit'),
    todoRefresh: document.getElementById('todo-refresh'),
    todoList: document.getElementById('todo-list'),
    todoEmpty: document.getElementById('todo-empty'),
    todoCount: document.getElementById('todo-count'),
    todoTemplate: document.getElementById('todo-item-template'),
    editDialog: document.getElementById('edit-dialog'),
    editForm: document.getElementById('edit-form'),
    editTitle: document.getElementById('edit-title'),
    editDescription: document.getElementById('edit-description'),
    editClose: document.getElementById('edit-close'),
    editCancel: document.getElementById('edit-cancel'),
    editSubmit: document.getElementById('edit-submit'),
    editTitleHeading: document.querySelector('#edit-dialog h2')
};

let messageTimer = null;
let editingTodoId = null;

class ApiError extends Error {
    constructor(status, message) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
        this.sessionHandled = false;
    }
}

async function request(path, options = {}) {
    const { method = 'GET', body, auth = true } = options;
    const headers = { Accept: 'application/json' };

    if (auth && state.token) {
        headers.Authorization = `Bearer ${state.token}`;
    }
    if (body !== undefined) {
        headers['Content-Type'] = 'application/json';
    }

    let response;
    try {
        response = await fetch(path, {
            method,
            headers,
            body: body === undefined ? undefined : JSON.stringify(body)
        });
    } catch (error) {
        throw new ApiError(0, '无法连接服务器，请确认后端服务已启动');
    }

    let payload = null;
    try {
        payload = await response.json();
    } catch (error) {
        payload = null;
    }

    if (!response.ok) {
        const message = payload && payload.msg
            ? payload.msg
            : `请求失败（HTTP ${response.status}）`;
        const apiError = new ApiError(response.status, message);

        if (response.status === 401 && auth && state.token) {
            clearSession();
            apiError.sessionHandled = true;
            showMessage('登录状态已失效，请重新登录', 'error');
        }
        throw apiError;
    }

    return payload ? payload.data : undefined;
}

function showMessage(text, type = 'info', autoHide = false) {
    window.clearTimeout(messageTimer);
    dom.globalMessage.textContent = text;
    dom.globalMessage.className = `message message--${type}`;
    if (autoHide) {
        messageTimer = window.setTimeout(hideMessage, 4500);
    }
}

function hideMessage() {
    window.clearTimeout(messageTimer);
    dom.globalMessage.className = 'message hidden';
    dom.globalMessage.textContent = '';
}

function showAuthView() {
    dom.appView.classList.add('hidden');
    dom.authView.classList.remove('hidden');
    dom.userBar.classList.add('hidden');
}

function showAppView() {
    dom.authView.classList.add('hidden');
    dom.appView.classList.remove('hidden');
    dom.userBar.classList.remove('hidden');
}

function setAuthTab(tab) {
    const loginActive = tab === 'login';
    dom.loginTab.classList.toggle('is-active', loginActive);
    dom.registerTab.classList.toggle('is-active', !loginActive);
    dom.loginTab.setAttribute('aria-selected', String(loginActive));
    dom.registerTab.setAttribute('aria-selected', String(!loginActive));
    dom.loginForm.classList.toggle('hidden', !loginActive);
    dom.registerForm.classList.toggle('hidden', loginActive);
}

function clearSession() {
    const previousUsername = state.user ? state.user.username : '';
    state.token = null;
    state.user = null;
    state.todos = [];
    sessionStorage.removeItem(TOKEN_KEY);

    dom.registerForm.reset();
    dom.passwordForm.reset();
    dom.nicknameForm.reset();
    dom.todoCreateForm.reset();
    dom.loginPassword.value = '';
    dom.loginUsername.value = previousUsername;
    closeEditDialog();

    renderUser();
    renderTodos();
    showAuthView();
    setAuthTab('login');
}

function enterSession(token, user) {
    state.token = token;
    state.user = user;
    sessionStorage.setItem(TOKEN_KEY, token);
    renderUser();
    showAppView();
}

function renderUser() {
    if (!state.user) {
        dom.currentUser.textContent = '';
        dom.profileId.textContent = '—';
        dom.profileUsername.textContent = '—';
        dom.profileNickname.textContent = '—';
        return;
    }

    const nickname = state.user.nickname || state.user.username;
    dom.currentUser.textContent = `${nickname}（${state.user.username}）`;
    dom.profileId.textContent = state.user.id ?? '—';
    dom.profileUsername.textContent = state.user.username ?? '—';
    dom.profileNickname.textContent = state.user.nickname ?? '未设置';
}

function renderTodos() {
    dom.todoList.replaceChildren();
    dom.todoCount.textContent = String(state.todos.length);
    dom.todoEmpty.classList.toggle('hidden', state.todos.length !== 0);

    for (const todo of state.todos) {
        const item = dom.todoTemplate.content.firstElementChild.cloneNode(true);
        const done = todo.isDone === 1;
        const badge = item.querySelector('.status-badge');
        const description = item.querySelector('.todo-description');
        const toggleButton = item.querySelector('.todo-toggle');
        const editButton = item.querySelector('.todo-edit');
        const deleteButton = item.querySelector('.todo-delete');

        item.classList.toggle('is-complete', done);
        item.querySelector('.todo-title').textContent = todo.title;
        description.textContent = todo.description || '';
        description.classList.toggle('hidden', !todo.description);
        item.querySelector('.todo-meta').textContent =
            `创建 ${formatDateTime(todo.createTime)} · 更新 ${formatDateTime(todo.updateTime)}`;

        badge.textContent = done ? '已完成' : '未完成';
        badge.classList.toggle('is-done', done);
        toggleButton.textContent = done ? '标记未完成' : '标记完成';

        toggleButton.addEventListener('click', () => toggleTodo(todo, toggleButton));
        editButton.addEventListener('click', () => openEditDialog(todo));
        deleteButton.addEventListener('click', () => deleteTodo(todo, deleteButton));

        dom.todoList.appendChild(item);
    }
}

function formatDateTime(value) {
    if (!value) {
        return '未知时间';
    }
    return String(value).replace('T', ' ').slice(0, 19);
}

function replaceTodo(updated) {
    state.todos = state.todos.map(todo => todo.id === updated.id ? updated : todo);
    renderTodos();
}

async function runWithButton(button, action) {
    if (button) {
        button.disabled = true;
    }
    try {
        await action();
    } catch (error) {
        if (!error.sessionHandled) {
            showMessage(error.message || '操作失败，请稍后重试', 'error');
        }
    } finally {
        if (button) {
            button.disabled = false;
        }
    }
}

async function loadTodos() {
    const todos = await request('/todo/list');
    state.todos = Array.isArray(todos) ? todos : [];
    renderTodos();
}

async function handleLogin(event) {
    event.preventDefault();
    await runWithButton(dom.loginSubmit, async () => {
        const username = dom.loginUsername.value.trim();
        const password = dom.loginPassword.value;
        if (!username || !password) {
            throw new Error('请输入用户名和密码');
        }

        const data = await request('/user/login', {
            method: 'POST',
            auth: false,
            body: { username, password }
        });
        if (!data || !data.token || !data.user) {
            throw new Error('登录响应格式错误');
        }

        enterSession(data.token, data.user);
        dom.loginForm.reset();
        hideMessage();
        showMessage('登录成功', 'success', true);
        await loadTodos();
    });
}

async function handleRegister(event) {
    event.preventDefault();
    await runWithButton(dom.registerSubmit, async () => {
        const username = dom.registerUsername.value.trim();
        const password = dom.registerPassword.value;
        const passwordConfirm = dom.registerPasswordConfirm.value;
        const nicknameValue = dom.registerNickname.value.trim();

        if (!username) {
            throw new Error('用户名不能为空');
        }
        if (password !== passwordConfirm) {
            throw new Error('两次输入的密码不一致');
        }

        const body = { username, password };
        if (nicknameValue) {
            body.nickname = nicknameValue;
        }

        await request('/user/register', {
            method: 'POST',
            auth: false,
            body
        });

        dom.registerForm.reset();
        dom.loginUsername.value = username;
        dom.loginPassword.value = '';
        setAuthTab('login');
        showMessage('注册成功，请使用新账号登录', 'success', true);
        dom.loginPassword.focus();
    });
}

async function handleLogout() {
    await runWithButton(dom.logoutButton, async () => {
        await request('/user/logout', { method: 'POST' });
        clearSession();
        showMessage('已退出登录', 'success', true);
    });
}

async function handleNicknameUpdate(event) {
    event.preventDefault();
    await runWithButton(dom.nicknameSubmit, async () => {
        const nickname = dom.nicknameInput.value.trim();
        if (!nickname) {
            throw new Error('昵称不能为空');
        }
        const updated = await request('/user/nickname', {
            method: 'PUT',
            body: { nickname }
        });
        state.user = updated;
        renderUser();
        dom.nicknameForm.reset();
        showMessage('昵称已更新', 'success', true);
    });
}

async function handlePasswordUpdate(event) {
    event.preventDefault();
    await runWithButton(dom.passwordSubmit, async () => {
        const oldPassword = dom.oldPassword.value;
        const newPassword = dom.newPassword.value;
        const confirmPassword = dom.newPasswordConfirm.value;

        if (!oldPassword || !newPassword) {
            throw new Error('请填写原密码和新密码');
        }
        if (newPassword !== confirmPassword) {
            throw new Error('两次输入的新密码不一致');
        }

        const username = state.user ? state.user.username : '';
        await request('/user/password', {
            method: 'PUT',
            body: { oldPassword, newPassword }
        });
        clearSession();
        dom.loginUsername.value = username;
        showMessage('密码已修改，请使用新密码重新登录', 'success');
    });
}

async function handleTodoCreate(event) {
    event.preventDefault();
    await runWithButton(dom.todoCreateSubmit, async () => {
        const title = dom.todoTitle.value.trim();
        const descriptionValue = dom.todoDescription.value.trim();
        if (!title) {
            throw new Error('待办标题不能为空');
        }

        const created = await request('/todo', {
            method: 'POST',
            body: {
                title,
                description: descriptionValue || null
            }
        });
        state.todos.unshift(created);
        renderTodos();
        dom.todoCreateForm.reset();
        showMessage('待办已创建', 'success', true);
    });
}

async function handleTodoRefresh() {
    await runWithButton(dom.todoRefresh, async () => {
        await loadTodos();
        showMessage('待办列表已刷新', 'success', true);
    });
}

async function toggleTodo(todo, button) {
    const nextValue = todo.isDone === 1 ? 0 : 1;
    await runWithButton(button, async () => {
        const updated = await request(`/todo/done/${encodeURIComponent(todo.id)}?isDone=${nextValue}`, {
            method: 'PUT'
        });
        replaceTodo(updated);
        showMessage(nextValue === 1 ? '已标记为完成' : '已标记为未完成', 'success', true);
    });
}

async function deleteTodo(todo, button) {
    if (!window.confirm(`确定删除“${todo.title}”吗？`)) {
        return;
    }
    await runWithButton(button, async () => {
        await request(`/todo/${encodeURIComponent(todo.id)}`, { method: 'DELETE' });
        state.todos = state.todos.filter(item => item.id !== todo.id);
        renderTodos();
        showMessage('待办已删除', 'success', true);
    });
}

function openEditDialog(todo) {
    editingTodoId = todo.id;
    dom.editTitle.value = todo.title;
    dom.editDescription.value = todo.description || '';
    if (!dom.editDialog.open) {
        dom.editDialog.showModal();
    }
}

function closeEditDialog() {
    editingTodoId = null;
    if (dom.editDialog.open) {
        dom.editDialog.close();
    }
}

async function handleEditSubmit(event) {
    event.preventDefault();
    await runWithButton(dom.editSubmit, async () => {
        if (editingTodoId === null) {
            throw new Error('没有可编辑的待办');
        }
        const title = dom.editTitle.value.trim();
        const descriptionValue = dom.editDescription.value.trim();
        if (!title) {
            throw new Error('待办标题不能为空');
        }

        const updated = await request('/todo/content', {
            method: 'PUT',
            body: {
                id: editingTodoId,
                title,
                description: descriptionValue || null
            }
        });
        closeEditDialog();
        replaceTodo(updated);
        showMessage('待办已更新', 'success', true);
    });
}

async function restoreSession() {
    try {
        const user = await request('/user/info');
        state.user = user;
        renderUser();
        showAppView();
        await loadTodos();
    } catch (error) {
        if (!error.sessionHandled) {
            clearSession();
            showMessage(error.message || '登录状态已失效，请重新登录', 'error');
        }
    }
}

function bindEvents() {
    dom.loginTab.addEventListener('click', () => {
        hideMessage();
        setAuthTab('login');
    });
    dom.registerTab.addEventListener('click', () => {
        hideMessage();
        setAuthTab('register');
    });

    dom.loginForm.addEventListener('submit', handleLogin);
    dom.registerForm.addEventListener('submit', handleRegister);
    dom.logoutButton.addEventListener('click', handleLogout);
    dom.nicknameForm.addEventListener('submit', handleNicknameUpdate);
    dom.passwordForm.addEventListener('submit', handlePasswordUpdate);
    dom.todoCreateForm.addEventListener('submit', handleTodoCreate);
    dom.todoRefresh.addEventListener('click', handleTodoRefresh);
    dom.editForm.addEventListener('submit', handleEditSubmit);
    dom.editClose.addEventListener('click', closeEditDialog);
    dom.editCancel.addEventListener('click', closeEditDialog);
    dom.editDialog.addEventListener('close', () => {
        editingTodoId = null;
    });
}

function init() {
    bindEvents();
    setAuthTab('login');
    renderUser();
    renderTodos();

    if (state.token) {
        restoreSession();
    } else {
        showAuthView();
    }
}

init();
