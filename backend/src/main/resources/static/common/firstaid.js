// Shows one big first-aid step at a time, with Back, Next and Read aloud
function showFirstAid(container, guide) {
    let current = 0;

    const make = (tag, text) => {
        const item = document.createElement(tag);
        item.textContent = text;
        return item;
    };

    const count = make("p", "");
    const step = make("p", "");
    step.style.fontSize = "1.6rem";
    const back = make("button", "Back");
    const next = make("button", "Next");
    const read = make("button", "Read aloud");

    read.hidden = !window.speechSynthesis || !window.SpeechSynthesisUtterance;

    function update() {
        window.speechSynthesis?.cancel(); // stop reading the previous step
        count.textContent = "Step " + (current + 1) + " of " + guide.steps.length;
        step.textContent = guide.steps[current];
        back.disabled = current === 0;
        next.disabled = current === guide.steps.length - 1;
    }

    back.onclick = () => { current--; update(); };
    next.onclick = () => { current++; update(); };
    read.onclick = () => {
        window.speechSynthesis?.cancel();
        speechSynthesis.speak(new SpeechSynthesisUtterance(step.textContent));
    };

    container.replaceChildren(make("h2", "First aid"), count, step, back, next, read,
        make("p", guide.disclaimer));
    update();
}