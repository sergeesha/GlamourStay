const API = "/api";
const state = {
    hotels: [],
    clients: [],
    rooms: [],
    selectedHotel: null,
    selectedRoom: null,
    lastSearch: null
};

const $ = (selector) => document.querySelector(selector);

function localDatePlus(days) {
    const date = new Date();
    date.setDate(date.getDate() + days);
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function money(value) {
    return new Intl.NumberFormat("ru-RU", { maximumFractionDigits: 0 }).format(Number(value || 0)) + " ₽";
}

function dateLabel(value) {
    if (!value) return "—";
    return new Intl.DateTimeFormat("ru-RU", { day: "numeric", month: "short", year: "numeric" })
        .format(new Date(`${value}T12:00:00`));
}

function nightsBetween(checkIn, checkOut) {
    if (!checkIn || !checkOut) return 0;
    return Math.round((new Date(`${checkOut}T12:00:00`) - new Date(`${checkIn}T12:00:00`)) / 86400000);
}

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, (char) => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;"
    })[char]);
}

async function apiRequest(path, options = {}) {
    const response = await fetch(`${API}${path}`, {
        ...options,
        headers: { "Content-Type": "application/json", ...(options.headers || {}) }
    });
    if (!response.ok) {
        let message = `Ошибка запроса (${response.status})`;
        try {
            const data = await response.json();
            message = data.message || data.error || message;
        } catch (_) {
            // Если сервер вернул не JSON, показываем обычную ошибку HTTP.
        }
        throw new Error(message);
    }
    if (response.status === 204) return null;
    return response.json();
}

function showMessage(message, success = false) {
    const element = $("#global-message");
    element.textContent = message;
    element.classList.toggle("success", success);
    element.hidden = false;
    if (success) {
        window.setTimeout(() => { element.hidden = true; }, 5200);
    }
}

function clearMessage() {
    $("#global-message").hidden = true;
    $("#global-message").textContent = "";
}

async function initialize() {
    const tomorrow = localDatePlus(1);
    const checkout = localDatePlus(3);
    $("#search-check-in").value = tomorrow;
    $("#search-check-out").value = checkout;
    $("#search-check-in").min = tomorrow;
    $("#search-check-out").min = localDatePlus(2);
    $("#booking-check-in").value = tomorrow;
    $("#booking-check-out").value = checkout;
    $("#booking-check-in").min = tomorrow;
    $("#booking-check-out").min = localDatePlus(2);

    bindEvents();
    try {
        const [hotels, clients] = await Promise.all([
            apiRequest("/hotels"),
            apiRequest("/clients")
        ]);
        state.hotels = hotels;
        state.clients = clients;
        renderHotels(hotels);
        renderClientOptions();
        await loadBookings();
    } catch (error) {
        $("#hotel-list").innerHTML = `<div class="empty-state"><h3>Не удалось подключиться к приложению</h3><p>${escapeHtml(error.message)}. Проверьте, запущено ли приложение Spring Boot.</p></div>`;
        $("#hotel-count").textContent = "Нет соединения";
    }
}

function bindEvents() {
    $("#search-form").addEventListener("submit", async (event) => {
        event.preventDefault();
        clearMessage();
        const checkIn = $("#search-check-in").value;
        const checkOut = $("#search-check-out").value;
        if (!checkIn || !checkOut || checkOut <= checkIn) {
            showMessage("Дата выезда должна быть позже даты заезда.");
            return;
        }
        state.lastSearch = {
            city: $("#search-city").value.trim(),
            name: $("#search-name").value.trim(),
            checkIn,
            checkOut,
            guestCount: Number($("#search-guests").value)
        };
        try {
            const params = new URLSearchParams();
            if (state.lastSearch.city) params.set("city", state.lastSearch.city);
            if (state.lastSearch.name) params.set("name", state.lastSearch.name);
            const hotels = await apiRequest(`/hotels${params.size ? `?${params.toString()}` : ""}`);
            state.hotels = hotels;
            renderHotels(hotels);
            $("#hotels").scrollIntoView({ behavior: "smooth", block: "start" });
            if (!hotels.length) showMessage("По вашему запросу ничего не найдено. Попробуйте изменить город или название отеля.");
        } catch (error) {
            showMessage(error.message);
        }
    });

    $("#hotel-list").addEventListener("click", async (event) => {
        const button = event.target.closest("[data-open-hotel]");
        if (!button) return;
        await openHotel(Number(button.dataset.openHotel));
    });

    $("#room-list").addEventListener("click", (event) => {
        const button = event.target.closest("[data-book-room]");
        if (!button) return;
        const room = state.rooms.find((item) => item.id === Number(button.dataset.bookRoom));
        if (room) selectRoom(room);
    });

    $("#close-rooms").addEventListener("click", () => {
        $("#rooms-section").hidden = true;
        $("#booking-section").hidden = true;
        state.selectedRoom = null;
    });

    $("#booking-form").addEventListener("submit", submitBooking);
    $("#booking-list").addEventListener("click", handleBookingAction);
    $("#booking-filter-client").addEventListener("change", loadBookings);

    $("#search-check-in").addEventListener("change", () => {
        const checkIn = $("#search-check-in").value;
        $("#search-check-out").min = checkIn ? nextDate(checkIn) : localDatePlus(2);
        if ($("#search-check-out").value <= checkIn) $("#search-check-out").value = nextDate(checkIn);
    });
    $("#booking-check-in").addEventListener("change", () => {
        const checkIn = $("#booking-check-in").value;
        $("#booking-check-out").min = checkIn ? nextDate(checkIn) : localDatePlus(2);
        if ($("#booking-check-out").value <= checkIn) $("#booking-check-out").value = nextDate(checkIn);
    });
}

function nextDate(value) {
    const [year, month, day] = value.split("-").map(Number);
    const date = new Date(year, month - 1, day);
    date.setDate(date.getDate() + 1);
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

function renderHotels(hotels) {
    $("#hotel-count").textContent = `${hotels.length} ${hotels.length === 1 ? "отель" : hotels.length > 1 && hotels.length < 5 ? "отеля" : "отелей"}`;
    if (!hotels.length) {
        $("#hotel-list").innerHTML = `<div class="empty-state"><h3>Пока ничего не нашли</h3><p>Измените параметры поиска, чтобы увидеть другие варианты.</p></div>`;
        return;
    }
    $("#hotel-list").innerHTML = hotels.map((hotel, index) => `
        <article class="hotel-card">
            <div class="hotel-card-top ${index % 3 === 1 ? "top-two" : index % 3 === 2 ? "top-three" : ""}">
                <span class="hotel-number">GLAMOUR STAY / 0${index + 1}</span>
                <span class="hotel-category">${index === 1 ? "City escape" : index === 2 ? "Slow living" : "Boutique stay"}</span>
            </div>
            <div class="hotel-card-body">
                <p class="hotel-location"><span aria-hidden="true">⌖</span> ${escapeHtml(hotel.city)}</p>
                <h3>${escapeHtml(hotel.name)}</h3>
                <p class="hotel-address">${escapeHtml(hotel.address)}</p>
                <div class="hotel-card-bottom">
                    <div><span class="price-label">Номер от</span><div class="hotel-price">${hotel.fromPrice == null ? "—" : money(hotel.fromPrice)} <small>/ ночь</small></div></div>
                    <button class="card-button" type="button" data-open-hotel="${hotel.id}">Выбрать номер <span aria-hidden="true">↗</span></button>
                </div>
            </div>
        </article>`).join("");
}

async function openHotel(hotelId) {
    clearMessage();
    const hotel = state.hotels.find((item) => item.id === hotelId) || await apiRequest(`/hotels/${hotelId}`);
    state.selectedHotel = hotel;
    const search = state.lastSearch || {
        checkIn: $("#search-check-in").value,
        checkOut: $("#search-check-out").value,
        guestCount: Number($("#search-guests").value)
    };
    try {
        // При заданных датах показываем только свободные номера, иначе — все номера отеля.
        const params = new URLSearchParams();
        if (search.checkIn && search.checkOut) {
            params.set("hotelId", hotelId);
            params.set("checkIn", search.checkIn);
            params.set("checkOut", search.checkOut);
            params.set("guestCount", String(search.guestCount || 2));
            state.rooms = await apiRequest(`/rooms/available?${params.toString()}`);
        } else {
            state.rooms = await apiRequest(`/hotels/${hotelId}/rooms`);
        }
        $("#rooms-title").textContent = hotel.name;
        $("#rooms-subtitle").textContent = `${hotel.city} · ${hotel.address}`;
        renderRooms(state.rooms);
        $("#rooms-section").hidden = false;
        $("#booking-section").hidden = true;
        state.selectedRoom = null;
        $("#rooms-section").scrollIntoView({ behavior: "smooth", block: "start" });
    } catch (error) {
        showMessage(error.message);
    }
}

function renderRooms(rooms) {
    if (!rooms.length) {
        $("#room-list").innerHTML = `<div class="empty-state"><h3>На выбранные даты свободных номеров нет</h3><p>Попробуйте другие даты или выберите другой отель.</p></div>`;
        return;
    }
    $("#room-list").innerHTML = rooms.map((room) => `
        <article class="room-card">
            <div><span class="room-type">${escapeHtml(room.roomTypeName)}</span><h3>Номер ${escapeHtml(room.number)}</h3><p class="room-meta">До ${room.capacity} гостей · ${escapeHtml(room.hotelName)}</p></div>
            <div class="room-price"><strong>${money(room.pricePerNight)}</strong><small>за ночь</small></div>
            <button class="button button-dark" type="button" data-book-room="${room.id}">Забронировать <span aria-hidden="true">↗</span></button>
        </article>`).join("");
}

function selectRoom(room) {
    const search = state.lastSearch || {
        checkIn: $("#search-check-in").value,
        checkOut: $("#search-check-out").value,
        guestCount: Number($("#search-guests").value)
    };
    state.selectedRoom = room;
    $("#booking-check-in").value = search.checkIn || localDatePlus(1);
    $("#booking-check-out").value = search.checkOut || localDatePlus(3);
    $("#booking-guests").value = String(Math.min(Number(search.guestCount || 2), room.capacity));
    $("#booking-check-in").min = localDatePlus(1);
    $("#booking-check-out").min = nextDate($("#booking-check-in").value);
    $("#selected-room-summary").innerHTML = `<strong>${escapeHtml(room.hotelName)} · № ${escapeHtml(room.number)}</strong><span>${escapeHtml(room.roomTypeName)} · ${money(room.pricePerNight)} за ночь · до ${room.capacity} гостей</span>`;
    $("#booking-section").hidden = false;
    $("#booking-section").scrollIntoView({ behavior: "smooth", block: "start" });
}

async function submitBooking(event) {
    event.preventDefault();
    clearMessage();
    if (!state.selectedRoom) {
        showMessage("Сначала выберите номер.");
        return;
    }
    const request = {
        clientId: Number($("#booking-client").value),
        roomId: state.selectedRoom.id,
        checkIn: $("#booking-check-in").value,
        checkOut: $("#booking-check-out").value,
        guestCount: Number($("#booking-guests").value)
    };
    const nights = nightsBetween(request.checkIn, request.checkOut);
    if (nights <= 0) {
        showMessage("Дата выезда должна быть позже даты заезда.");
        return;
    }
    if (request.guestCount > state.selectedRoom.capacity) {
        showMessage(`Этот номер рассчитан максимум на ${state.selectedRoom.capacity} гостей.`);
        return;
    }
    try {
        const booking = await apiRequest("/bookings", { method: "POST", body: JSON.stringify(request) });
        showMessage(`Бронирование № ${booking.bookingId} создано. Стоимость: ${money(booking.total)} за ${booking.nights} ночи(ей).`, true);
        $("#booking-section").hidden = true;
        await loadBookings();
        $("#bookings").scrollIntoView({ behavior: "smooth", block: "start" });
    } catch (error) {
        showMessage(error.message);
    }
}

function renderClientOptions() {
    const options = state.clients.map((client) => `<option value="${client.id}">${escapeHtml(client.fullName)}</option>`).join("");
    $("#booking-client").innerHTML = options || `<option value="">Нет клиентов</option>`;
    $("#booking-filter-client").innerHTML = `<option value="">Все клиенты</option>${options}`;
}

async function loadBookings() {
    try {
        const clientId = $("#booking-filter-client").value;
        const params = new URLSearchParams();
        if (clientId) params.set("clientId", clientId);
        const bookings = await apiRequest(`/bookings${params.size ? `?${params.toString()}` : ""}`);
        renderBookings(bookings);
    } catch (error) {
        $("#booking-list").innerHTML = `<div class="empty-state"><h3>Не удалось загрузить бронирования</h3><p>${escapeHtml(error.message)}</p></div>`;
    }
}

function statusLabel(status) {
    return ({ CREATED: "Создано", CONFIRMED: "Подтверждено", COMPLETED: "Завершено", CANCELLED: "Отменено" })[status] || status;
}

function renderBookings(bookings) {
    if (!bookings.length) {
        $("#booking-list").innerHTML = `<div class="empty-state"><h3>Бронирований пока нет</h3><p>Выберите отель и номер — здесь появится информация о вашей поездке.</p></div>`;
        return;
    }
    $("#booking-list").innerHTML = bookings.map((booking) => `
        <article class="booking-card">
            <div><span class="booking-number">BOOKING / ${String(booking.bookingId).padStart(4, "0")}</span><h3>${escapeHtml(booking.hotelName)}</h3><p>Номер ${escapeHtml(booking.roomNumber)} · ${escapeHtml(booking.clientName)}</p><span class="status-pill ${booking.status.toLowerCase()}">${statusLabel(booking.status)}</span></div>
            <div class="booking-date"><strong>${dateLabel(booking.checkIn)} — ${dateLabel(booking.checkOut)}</strong><span>${booking.nights} ночи · ${booking.guestCount} гостей · ${money(booking.pricePerNight)} / ночь</span></div>
            <div class="booking-total"><strong>${money(booking.total)}</strong><span class="price-label">за весь период</span></div>
            <div class="booking-actions">${booking.status === "CREATED" ? `<button class="small-action" type="button" data-confirm-booking="${booking.bookingId}">Подтвердить</button>` : ""}${["CREATED", "CONFIRMED"].includes(booking.status) ? `<button class="small-action danger" type="button" data-cancel-booking="${booking.bookingId}">Отменить</button>` : ""}</div>
        </article>`).join("");
}

async function handleBookingAction(event) {
    const confirmButton = event.target.closest("[data-confirm-booking]");
    const cancelButton = event.target.closest("[data-cancel-booking]");
    if (!confirmButton && !cancelButton) return;
    const id = confirmButton ? confirmButton.dataset.confirmBooking : cancelButton.dataset.cancelBooking;
    try {
        const booking = await apiRequest(`/bookings/${id}/${confirmButton ? "confirm" : "cancel"}`, { method: "POST" });
        showMessage(`Бронирование № ${booking.bookingId}: ${statusLabel(booking.status).toLowerCase()}.`, true);
        await loadBookings();
        // После отмены обновляем список номеров, если он открыт: место снова может стать свободным.
        if (state.selectedHotel && !$("#rooms-section").hidden) await openHotel(state.selectedHotel.id);
    } catch (error) {
        showMessage(error.message);
    }
}

initialize();
