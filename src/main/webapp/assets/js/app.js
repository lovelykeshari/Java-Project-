document.addEventListener("DOMContentLoaded", function () {
    // Mobile navbar toggle
    const navToggle = document.getElementById("navToggle");
    const navLinks = document.getElementById("navLinks");
    if (navToggle && navLinks) {
        navToggle.addEventListener("click", function () {
            navLinks.classList.toggle("open");
        });
    }

    // Mobile dashboard sidebar toggle
    const sidebarToggle = document.getElementById("sidebarToggle");
    const sidebar = document.getElementById("dashboardSidebar");
    if (sidebarToggle && sidebar) {
        sidebarToggle.addEventListener("click", function () {
            sidebar.classList.toggle("open");
        });
    }

    // Client-side event search & category filtering on /events
    const searchInput = document.getElementById("eventSearch");
    const categorySelect = document.getElementById("categoryFilter");
    const eventCards = document.querySelectorAll("[data-event-card]");
    const emptyState = document.getElementById("eventsEmptyFilter");

    function filterEvents() {
        if (!eventCards.length) return;
        const query = (searchInput ? searchInput.value : "").trim().toLowerCase();
        const category = (categorySelect ? categorySelect.value : "ALL").toLowerCase();
        let visibleCount = 0;

        eventCards.forEach(function (card) {
            const title = (card.dataset.title || "").toLowerCase();
            const city = (card.dataset.city || "").toLowerCase();
            const cat = (card.dataset.category || "").toLowerCase();
            const matchesQuery = !query || title.includes(query) || city.includes(query);
            const matchesCat = category === "all" || cat === category;
            const show = matchesQuery && matchesCat;
            card.style.display = show ? "" : "none";
            if (show) visibleCount++;
        });

        if (emptyState) {
            emptyState.style.display = visibleCount === 0 ? "block" : "none";
        }
    }

    if (searchInput) searchInput.addEventListener("input", filterEvents);
    if (categorySelect) categorySelect.addEventListener("change", filterEvents);

    // Basic client-side form confirmation for prototype actions
    document.querySelectorAll("[data-prototype-form]").forEach(function (form) {
        form.addEventListener("submit", function (e) {
            const mode = form.dataset.prototypeForm;
            if (mode === "preview-only") {
                e.preventDefault();
                const notice = document.getElementById("prototypeToast");
                if (notice) {
                    notice.textContent = "Prototype UI preview: connect MySQL and sign in to persist this action.";
                    notice.style.display = "block";
                }
            }
        });
    });
});
