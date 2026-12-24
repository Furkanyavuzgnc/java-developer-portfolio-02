// The page never asks for the state: it only listens to the events of the
// server. EventSource connects again automatically if the connection is lost.

const cards = new Map(); // id -> {element, auction, endsAt}
const nameInput = document.getElementById("name");
const message = document.getElementById("message");
const connection = document.getElementById("connection");

const source = new EventSource("/api/auctions/live");
source.onopen = () => connection.textContent = "Live";
source.onerror = () => connection.textContent = "Connection lost, trying again...";
source.addEventListener("auction", event => show(JSON.parse(event.data)));

nameInput.addEventListener("input", () => cards.forEach(draw));

function show(auction) {

    let card = cards.get(auction.id);

    if (!card) {
        const element = document.getElementById("card").content.firstElementChild.cloneNode(true);
        element.querySelector("form").addEventListener("submit", event => {
            event.preventDefault();
            bid(auction.id, element.querySelector("input"));
        });
        document.getElementById("auctions").append(element);
        card = {element, auction};
        cards.set(auction.id, card);
    } else if (auction.version < card.auction.version) {
        return;
    }

    card.auction = auction;
    // A local clock that is wrong does not matter: only the difference counts.
    card.endsAt = performance.now() + auction.remainingMillis;
    draw(card);
}

function draw(card) {
    const {element, auction} = card;
    const open = auction.status === "OPEN";
    const find = selector => element.querySelector(selector);

    // textContent never interprets HTML, so names like <script> are harmless.
    find("h2").textContent = auction.title;
    find(".price").textContent = "€ " + (auction.highestBid ?? auction.minimumBid).toLocaleString("en");
    find(".leader").textContent = auction.highestBidder
        ? `${open ? "Highest bid" : "Sold to"}: ${auction.highestBidder} (${auction.bidCount} ${auction.bidCount === 1 ? "bid" : "bids"})`
        : open ? "No bids yet" : "Not sold";
    find("input").min = auction.minimumBid;
    find("input").placeholder = auction.minimumBid;
    find("input").disabled = !open;
    find("button").disabled = !open;
    element.classList.toggle("closed", !open);
    element.classList.toggle("leading", auction.highestBidder !== null
        && auction.highestBidder === nameInput.value.trim());
    drawTime(card);
}

function drawTime({element, auction, endsAt}) {
    const seconds = Math.max(0, Math.ceil((endsAt - performance.now()) / 1000));
    const time = element.querySelector(".time");
    time.textContent = auction.status === "OPEN"
        ? `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")} left` : "Closed";
    time.classList.toggle("urgent", auction.status === "OPEN" && seconds <= 15);
}

setInterval(() => cards.forEach(drawTime), 250);

async function bid(id, input) {
    message.textContent = "";
    if (nameInput.value.trim() === "") {
        message.textContent = "Please enter your name first.";
        nameInput.focus();
        return;
    }
    try {
        const response = await fetch(`/api/auctions/${id}/bids`, {
            method: "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify({bidder: nameInput.value, amount: Number(input.value)})
        });
        if (response.ok) {
            input.value = "";
        } else {
            message.textContent = (await response.json()).detail;
        }
    } catch {
        message.textContent = "The server cannot be reached.";
    }
}
