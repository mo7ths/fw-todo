(function () {
    const root = document.documentElement;
    let theme = 'dark';

    try {
        const saved = localStorage.getItem('theme');
        if (saved === 'light' || saved === 'dark') theme = saved;
    } catch (error) {
        // The switch still works for this page when storage is unavailable.
    }

    function applyTheme() {
        root.dataset.theme = theme;
    }

    applyTheme();

    document.addEventListener('DOMContentLoaded', function () {
        const main = document.querySelector('main.container');
        if (!main) return;

        const button = document.createElement('button');
        button.type = 'button';
        button.className = 'btn sub theme-toggle';

        function updateButton() {
            button.textContent = theme === 'dark' ? 'ライトモードに切り替え' : 'ダークモードに切り替え';
        }

        button.addEventListener('click', function () {
            theme = theme === 'dark' ? 'light' : 'dark';
            applyTheme();
            updateButton();
            try {
                localStorage.setItem('theme', theme);
            } catch (error) {
                // The current page can still change themes without storage.
            }
        });

        updateButton();
        main.append(button);
    });
}());
