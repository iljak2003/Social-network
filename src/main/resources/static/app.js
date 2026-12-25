const $ = selector => document.querySelector(selector)
const main = $('main'), dialog = $('dialog')
const paths = {
    people: 'M16 21v-2a5 5 0 0 0-5-5H7a5 5 0 0 0-5 5v2 M13 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M17 4q6 3 0 7m1 4q4 1 4 6',
    user: 'M20 21a8 7 0 0 0-16 0 M16 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0',
    heart: 'M12 21 3 12C-3 4 7 0 12 6c5-6 15-2 9 6Z',
    arrow: 'M4 12h16m-7-7 7 7-7 7', back: 'M20 12H4m7-7-7 7 7 7',
    down: 'm6 9 6 6 6-6', plus: 'M5 12h14M12 5v14', close: 'M6 6l12 12M6 18 18 6',
    search: 'M18 10a8 8 0 1 1-16 0 8 8 0 1 1 16 0m-2 6 6 6',
    photo: 'M3 3h18v18H3zM3 17l6-6 4 4 3-3 5 5M16 8h.1',
    edit: 'M4 16 17 3l4 4L8 20l-5 1zM14 6l4 4',
    trash: 'M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7m4-7v7',
    lock: 'M5 10h14v11H5zM8 10V7a4 4 0 0 1 8 0v3'
}
const icon = name => `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${paths[name]}"/></svg>`
const esc = value => String(value ?? '').replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;').replaceAll('"', '&quot;')
const button = (action, text, symbol = '', style = '') => `<button class="${style}" data-action="${action}">${symbol ? icon(symbol) : ''}${text}</button>`
let users = [], me, following = [], blocked = [], friends = [], current, album = [], revision = 0
const lookup = id => users.find(u => u.id === id)
const route = () => location.hash.slice(1).split('/')
const url = u => '/users/' + u.id
const age = n => n + ' ' + (n % 100 >= 11 && n % 100 <= 14 ? 'лет' : n % 10 === 1 ? 'год' : [2, 3, 4].includes(n % 10) ? 'года' : 'лет')
const variant = u => users.indexOf(u) % 4

function avatar(u, big = false) {
    const letters = u.name.trim().split(/\s+/).slice(0, 2).map(s => Array.from(s)[0]).join('').toUpperCase()
    return `<span class="avatar theme${variant(u)} ${big ? 'big' : ''}">${esc(letters)}</span>`
}

function cover(u) {
    return `<div class="cover"><img src="/cover${variant(u)}.svg" alt=""></div>`
}

async function api(path, method = 'GET', data) {
    const form = data instanceof FormData
    const response = await fetch(path, {
        method,
        headers: data && !form ? {'Content-Type': 'application/json'} : {},
        body: form ? data : JSON.stringify(data),
        cache: 'no-store'
    })
    const result = await response.json().catch(() => null)
    if (!response.ok) throw new Error(response.status === 413 ? 'Слишком большой файл' : result?.detail || 'Ошибка запроса (' + response.status + ')')
    return result
}

function empty(title, detail = '', symbol = 'people', extra = '') {
    return `<div class="empty">${icon(symbol)}<h2>${esc(title)}</h2><p>${esc(detail)}</p>${extra}</div>`
}

function details(u) {
    return `<div class="meta">${age(u.age)}<i></i>${u.sex ? 'Мужской' : 'Женский'}${u.zodiacSign ? '<i></i>' + esc(u.zodiacSign) : ''}</div>`
}

function cards(list) {
    return '<div class="grid">' + list.map(u => `<article class="card">${cover(u)}<div class="info">${avatar(u, true)}
 <div class="row"><h2><a href="#profile/${u.id}">${esc(u.name)}</a></h2>
 <span class="badge">${u === me ? 'Это вы' : friends.includes(u.id) ? 'Друг' : following.includes(u.id) ? 'Подписка' : blocked.includes(u.id) ? 'Заблокирован' : ''}</span></div>
 ${details(u)}<a class="btn" href="#profile/${u.id}">Открыть профиль ${icon('arrow')}</a></div></article>`).join('') + '</div>'
}

function directory(page) {
    const people = page === 'people'
    const list = people ? users : users.filter(u => ({following, blocked, friends})[page].includes(u.id))
    main.innerHTML = `<div class="row"><h1>${people ? 'Люди' : 'Мои связи'} <span class="count">${list.length}</span></h1>${people ? button('create', 'Новый профиль', 'plus', 'primary') : ''}</div>
 ${people ? '' : `<div class="tabs">${[['following', 'Подписки'], ['friends', 'Друзья'], ['blocked', 'Чёрный список']].map(([key, title]) => `<a href="#${key}" class="${page === key ? 'active' : ''}">${title}</a>`).join('')}</div>`}
 ${list.length ? '<label class="search">' + icon('search') + '<input type="search" aria-label="Поиск по имени" placeholder="Поиск по имени"></label>' : ''}<section></section>`
    const show = query => {
        const filtered = list.filter(u => u.name.toLowerCase().includes(query.trim().toLowerCase()))
        $('.count').textContent = filtered.length
        $('section').innerHTML = filtered.length ? cards(filtered) : query ? empty('Никого не нашли', 'Попробуйте другое имя') : empty(people ? 'Здесь пока никого нет' : 'Список пока пуст', people ? 'Создайте первый профиль' : '', 'people', people ? '' : '<a class="btn" href="#people">Найти людей</a>')
    }
    if ($('.search input')) $('.search input').oninput = e => show(e.target.value)
    show('')
}

const photoPath = (type, name) => url(current) + '/photos/' + type + '?' + new URLSearchParams({
    viewer: me.id,
    fotoName: name
})

async function profile(u, rev) {
    if (!u) {
        main.innerHTML = empty('Профиль не найден', '', 'user', '<a class="btn" href="#people">Все люди</a>');
        return
    }
    const own = u === me, banned = blocked.includes(u.id), sub = following.includes(u.id),
        friend = friends.includes(u.id)
    let controls
    if (own) controls = button('edit', 'Редактировать', 'edit') + button('upload', 'Добавить фото', 'plus', 'primary')
    else if (!me) controls = button('choose', 'Выбрать свой профиль', 'user', 'primary')
    else if (banned) controls = button('unblock', 'Разблокировать')
    else controls = button(sub ? 'unfollow' : 'follow', sub ? 'Отписаться' : 'Подписаться', sub ? '' : 'plus', 'primary') + button('block', 'Заблокировать', '', 'danger')
    main.innerHTML = `<a class="back" href="#people">${icon('back')} Все люди</a><article class="panel">${cover(u)}<div class="info">${avatar(u, true)}
 <div class="row"><h1>${esc(u.name)}</h1><div class="actions">${controls}</div></div>${details(u)}</div></article>
 <div class="tabs"><a class="active" href="#profile/${u.id}">Фотографии</a>${own ? '<a href="#friends">Друзья</a><a href="#following">Подписки</a>' : friend ? '<span class="badge">Вы друзья</span>' : ''}</div><section></section>`
    if (!own && !sub) {
        $('section').innerHTML = empty(banned ? 'Профиль заблокирован' : 'Закрытый альбом', banned ? '' : me ? 'Подпишитесь, чтобы видеть фотографии' : 'Выберите свой профиль для просмотра фотографий', 'lock')
        return
    }
    const names = await api(url(u) + '/photos?viewer=' + me.id)
    if (rev !== revision) return
    album = names
    if (!album.length) {
        $('section').innerHTML = empty('Пока нет фотографий', own ? 'Добавьте первое фото в свой альбом' : '', 'photo')
        return
    }

    $('section').innerHTML = '<div class="photos">' + album.map((name, i) => {
        let actions = ''
        if (friend) {
            actions = `<button class="icon like" data-action="like" disabled aria-label="Поставить лайк">
                ${icon('heart')}<span id="likes${i}">…</span></button>`
        } else if (own) {
            actions = `<span class="row like-total">${icon('heart')}<span id="likes${i}">…</span></span>
                <button class="icon danger" aria-label="Удалить фото" data-action="remove">${icon('trash')}</button>`
        }
        return `<article class="card" data-index="${i}">
            <button class="photo" data-action="view">
                <img loading="lazy" src="${esc(photoPath('file', name))}" alt="${esc(name)}">
            </button>
            <div class="row caption"><strong>${esc(name)}</strong>${actions}</div>
        </article>`
    }).join('') + '</div>'

    if (own || friend) {
        album.forEach((name, i) => loadLikes(name, i, friend, rev))
    }
}

function setLike(btn, liked) {
    btn.classList.toggle('liked', liked)
    btn.setAttribute('aria-pressed', String(liked))
    btn.setAttribute('aria-label', liked ? 'Убрать лайк' : 'Поставить лайк')
}

async function loadLikes(name, index, friend, rev) {
    const count = $('#likes' + index)
    try {
        const [total, liked] = await Promise.all([
            api(photoPath('likes', name)),
            friend && api(photoPath('liked', name))
        ])
        if (rev !== revision) return
        count.textContent = total
        if (friend) {
            const btn = count.closest('button')
            setLike(btn, liked)
            btn.disabled = false
        } else {
            count.closest('.like-total').classList.toggle('liked', total > 0)
        }
    } catch (error) {
        if (rev !== revision) return
        count.textContent = '—'
        report(error)
    }
}

async function render() {
    const rev = ++revision
    main.inert = true
    try {
        const list = await api('/users')
        if (rev !== revision) return
        users = list.sort((a, b) => a.name.localeCompare(b.name, 'ru') || a.id.localeCompare(b.id))
        me = lookup(localStorage.getItem('profile'))
        const [key, id] = route()
        const page = ['mine', 'profile', 'following', 'friends', 'blocked'].includes(key) ? key : 'people'
        current = page === 'mine' ? me : lookup(id)
        const connections = ['following', 'blocked', 'friends'].includes(page)
        $('nav').innerHTML = [['people', 'Люди', 'people'], ['mine', 'Моя страница', 'user'], ['following', 'Мои связи', 'heart']].map(([key, title, symbol]) => `<a href="#${key}" class="${key === (connections ? 'following' : page === 'profile' && current === me ? 'mine' : page) ? 'active' : ''}">${icon(symbol)}${title}</a>`).join('')
        $('#account').innerHTML = button('choose', (me ? avatar(me) + '<strong>' + esc(me.name) + '</strong>' : 'Выбрать профиль') + icon('down'))
        if (!me && (connections || page === 'mine')) {
            main.innerHTML = empty('Выберите профиль', 'Укажите, от чьего имени хотите действовать', 'user', button('choose', 'Выбрать профиль', '', 'primary'))
            return
        }
        const [subs, bans] = me ? await Promise.all(['following', 'blacklist'].map(k => api(url(me) + '/' + k))) : [[], []]
        if (rev !== revision) return
        const mutual = await Promise.all(subs.map(async target => await api(url(me) + '/friends/' + target) ? target : null))
        if (rev !== revision) return
        following = subs;
        blocked = bans;
        friends = mutual.filter(Boolean)
        document.title = 'Круг — ' + (current?.name || (connections ? 'Мои связи' : 'Люди'))
        if (page === 'mine' || page === 'profile') await profile(current, rev)
        else directory(page)
    } catch (error) {
        if (rev === revision) main.innerHTML = empty('Не удалось загрузить страницу', error.message, 'lock', button('retry', 'Обновить'))
    } finally {
        if (rev === revision) main.inert = false
    }
}

function modal(title, content) {
    dialog.innerHTML = `<div class="row"><h2>${esc(title)}</h2><button class="icon" aria-label="Закрыть" data-action="close">${icon('close')}</button></div>${content}<div class="error" role="alert"></div>`
    dialog.setAttribute('aria-label', title)
    if (!dialog.open) dialog.showModal()
}

function choose() {
    modal('Выберите профиль', '<div class="choices">' + users.map(u => `<button data-action="select" data-id="${u.id}">${avatar(u)}${esc(u.name)} · ${age(u.age)}</button>`).join('') + button('create', 'Новый профиль', 'plus', 'primary') + '</div>')
}

function editor(u) {
    modal(u ? 'Редактировать профиль' : 'Новый профиль', `<form id="editor">
 <label>Имя<input name="name" maxlength="100" required value="${esc(u?.name)}"></label>
 <label>Возраст<input type="number" min="0" max="2147483647" name="age" required value="${u?.age ?? ''}"></label>
 <label>Пол<select name="sex" required><option value="">Выберите пол</option><option value="true" ${u?.sex === true ? 'selected' : ''}>Мужской</option><option value="false" ${u?.sex === false ? 'selected' : ''}>Женский</option></select></label>
 <label>Знак зодиака<input name="zodiacSign" maxlength="11" placeholder="Необязательно" value="${esc(u?.zodiacSign)}"></label>
 <button class="primary">${u ? 'Сохранить' : 'Создать профиль'}</button></form>
 ${u ? '<div class="choices">' + button('delete', 'Удалить профиль', 'trash', 'danger') + '</div>' : ''}`)
    $('#editor').onsubmit = e => submit(e, async data => {
        const body = Object.fromEntries(data)
        body.age = Number(body.age);
        body.sex = body.sex === 'true';
        body.name = body.name.trim()
        body.zodiacSign = body.zodiacSign.trim() || '-'
        const saved = await api(u ? url(u) : '/users', u ? 'PATCH' : 'POST', body)
        select(saved.id)
    })
}

function select(id) {
    localStorage.setItem('profile', id)
    go('mine')
}

function go(hash) {
    dialog.close()
    if (location.hash === '#' + hash) render()
    else location.hash = hash
}

function upload() {
    modal('Добавить фото', `<form id="upload"><label>Фотография до 1 МБ<input type="file" name="file" accept="image/jpeg,image/png,image/webp,image/gif" required></label>
 <label>Название<input name="fotoName" required maxlength="100"></label><button class="primary">Загрузить</button></form>`)
    $('#upload').onsubmit = e => submit(e, async data => {
        if (!['image/jpeg', 'image/webp', 'image/png', 'image/gif'].includes(data.get('file').type)) throw new Error('Выберите JPEG, PNG, GIF или WebP')
        if (data.get('file').size > 1024 * 1024) throw new Error('Размер файла превышает 1 МБ')
        data.set('fotoName', data.get('fotoName').trim())
        await api(url(me) + '/photos', 'POST', data)
        dialog.close();
        await render()
    })
}

async function submit(e, callback) {
    e.preventDefault()
    const form = e.target, btn = form.querySelector('button')
    btn.disabled = true
    try {
        await callback(new FormData(form))
    } catch (error) {
        report(error)
    } finally {
        btn.disabled = false
    }
}

function confirmAction(title, text, callback) {
    modal(title, `<p>${esc(text)}</p><form><button class="danger">Подтвердить</button></form>`)
    $('dialog form').onsubmit = e => submit(e, async () => {
        await callback();
        dialog.close();
        await render()
    })
}

let timer

function report(error) {
    if (dialog.open) {
        $('.error').textContent = error.message;
        return
    }
    const toast = $('#toast')
    toast.textContent = error.message;
    toast.hidden = false
    clearTimeout(timer);
    timer = setTimeout(() => toast.hidden = true, 4500)
}

document.addEventListener('click', async e => {
    const btn = e.target.closest('[data-action]')
    if (!btn) return
    const action = btn.dataset.action
    const index = btn.closest('[data-index]')?.dataset.index, name = album[index]
    btn.disabled = true
    try {
        switch (action) {
            case 'retry':
                return render()
            case 'close':
                return dialog.close()
            case 'choose':
                return choose()
            case 'create':
                return editor()
            case 'edit':
                return editor(me)
            case 'select':
                return select(btn.dataset.id)
            case 'upload':
                return upload()
            case 'view':
                return modal(name, `<img class="zoom" src="${esc(photoPath('file', name))}" alt="${esc(name)}">`)
            case 'remove':
                return confirmAction('Удалить фото?', name, () => api(url(me) + '/photos?' + new URLSearchParams({fotoName: name}), 'DELETE'))
            case 'delete':
                return confirmAction('Удалить профиль?', 'Все фотографии и связи будут удалены без возможности восстановления.', async () => {
                    await api(url(me), 'DELETE');
                    localStorage.removeItem('profile');
                    location.hash = 'people'
                })
            case 'like': {
                const path = photoPath('likes', name)
                const liked = btn.getAttribute('aria-pressed') === 'true'
                await api(path, liked ? 'DELETE' : 'POST')
                setLike(btn, !liked)
                btn.querySelector('span').textContent = await api(path)
                return
            }
            case 'follow':
                await api(url(me) + '/following', 'POST', {idToSub: current.id});
                break
            case 'unfollow':
                await api(url(me) + '/following/' + current.id, 'DELETE');
                break
            case 'block':
                return confirmAction('Заблокировать профиль?', 'Обе подписки будут отменены.', () => api(url(me) + '/blacklist/' + current.id, 'PUT'))
            case 'unblock':
                await api(url(me) + '/blacklist/' + current.id, 'DELETE');
                break
        }
        await render()
    } catch (error) {
        report(error)
    } finally {
        btn.disabled = false
    }
})
window.addEventListener('storage', event => {
    if (event.key === 'profile') {
        dialog.close()
        render()
    }
})
window.addEventListener('hashchange', () => {
    dialog.close();
    window.scrollTo(0, 0);
    render()
})
render()
