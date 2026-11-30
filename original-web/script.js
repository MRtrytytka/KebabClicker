let points = 0;
let clickValue = 1;
let rebirthPoints = 0;
let prestigePoints = 0;
let clickCount = 0;
let totalPoints = 0;
let autoClickerInterval = null;
let restaurantUnlocked = false;
let restaurantInterval = null;
let eventPoints = 0;
let currentWeather = "Słonecznie";
let isDay = true;

// FUNKCJA DO FORMATOWANIA LICZB Z PRZECINKAMI
function formatNumber(number) {
    return Math.floor(number).toString().replace(/\B(?=(\d{3})+(?!\d))/g, ",");
}

// FUNKCJA DO POKAZYWANIA NEWS MODAL
function showNewsModal() {
    console.log('=== SHOW NEWS MODAL ===');
    
    const newsModal = document.getElementById('newsModal');
    const closeButton = document.getElementById('closeModal');
    
    console.log('News modal:', newsModal);
    console.log('Close button:', closeButton);
    
    if (!newsModal) {
        console.error('❌ News modal not found!');
        return;
    }
    
    if (!closeButton) {
        console.error('❌ Close button not found!');
        return;
    }
    
    // POKAŻ MODAL
    newsModal.style.display = 'block';
    console.log('✅ News modal displayed');
    
    // DODAJ EVENT LISTENER DLA ZAMYKANIA
    closeButton.addEventListener('click', function() {
        console.log('Closing news modal');
        newsModal.style.display = 'none';
    });
    
    // ZAMYKANIE PO KLIKNIĘCIU POZA MODALEM
    newsModal.addEventListener('click', function(event) {
        if (event.target === newsModal) {
            console.log('Closing news modal (outside click)');
            newsModal.style.display = 'none';
        }
    });
}

// Statystyki
let goldenKebabsClicked = 0;
let legendaryKebabsClicked = 0;

// Zabezpieczenie przed spamem
let lastClickTime = 0;
const minClickInterval = 50; // 50ms między kliknięciami
let enterPressed = false;

// Osiągnięcia
let newUnlocks = [];

const upgradeData = [
    { id: "upgrade1", name: "Dodatkowa porcja", cost: 10, value: 1 },
    { id: "upgrade2", name: "Sos czosnkowy", cost: 50, value: 5 },
    { id: "upgrade3", name: "Podwójna porcja", cost: 100, value: 10 },
    { id: "upgrade4", name: "Frytki", cost: 200, value: 20 },
    { id: "upgrade5", name: "Menu rodzinne", cost: 500, value: 50 },
    { id: "upgrade6", name: "Kebab gigant", cost: 1000, value: 100 },
    { id: "autoClicker", name: "Autoklik", cost: 1000, value: 1 }
];
let upgradeCosts = upgradeData.map(data => data.cost);
let upgradePurchases = upgradeData.map(() => 0);

const restaurantUpgrades = [
    { id: "chefUpgrade", name: "Kucharz", baseCost: 500, value: 5, count: 0, desc: "5 pkt/s" },
    { id: "waiterUpgrade", name: "Kelner", baseCost: 1000, value: 0.1, count: 0, desc: "+10% kliknięć" },
    { id: "deliveryUpgrade", name: "Dostawca", baseCost: 2000, value: 20, count: 0, desc: "+20 pkt za Złoty Kebab" }
];
let goldenKebabValue = 50;
let legendaryKebabValue = 500;

const events = [
    {
        name: "Festiwal Kebaba", startDay: 1, startHour: 0, endDay: 3, endHour: 12, goldenChance: 0.2, eventPointsPerGolden: 10,
        shopItems: [
            { id: "festivalSkin", name: "Kebab Festiwalowy (Skin)", cost: 500, action: () => document.getElementById('kebabIcon').innerHTML = `<span role="img" aria-label="Kebab">🌟🍢</span>` },
            { id: "multiplier24h", name: "Mnożnik x2 (24h)", cost: 1000, action: () => { let orig = clickValue; clickValue *= 2; setTimeout(() => clickValue = orig, 24 * 60 * 60 * 1000); } },
            { id: "decorations", name: "Dekoracje (+10% pkt kucharz)", cost: 1500, action: () => restaurantUpgrades[0].value *= 1.1 }
        ]
    },
    {
        name: "Kebabowy Maraton", startDay: 3, startHour: 12, endDay: 5, endHour: 23, clickMultiplier: 2, eventPointsPerClick: 1,
        shopItems: [
            { id: "marathonSkin", name: "Kebab Maratoński (Skin)", cost: 600, action: () => document.getElementById('kebabIcon').innerHTML = `<span role="img" aria-label="Kebab">🏃🍢</span>` },
            { id: "autoClickBoost", name: "+5 pkt/s Auto (24h)", cost: 1200, action: () => { upgradePurchases[6] += 5; setTimeout(() => upgradePurchases[6] -= 5, 24 * 60 * 60 * 1000); } },
            { id: "goldenBoost", name: "+50% Złoty Kebab", cost: 1800, action: () => goldenKebabValue *= 1.5 }
        ]
    },
    {
        name: "Weekend Smaków", startDay: 6, startHour: 0, endDay: 0, endHour: 23, chefMultiplier: 3, eventPointsPerSecond: 2,
        shopItems: [
            { id: "weekendSkin", name: "Kebab Smakowy (Skin)", cost: 700, action: () => document.getElementById('kebabIcon').innerHTML = `<span role="img" aria-label="Kebab">🍔🍢</span>` },
            { id: "rebirthBoost", name: "+1 Rebirth Point", cost: 1500, action: () => rebirthPoints += 1 },
            { id: "clickBoost", name: "+20% Kliknięcia", cost: 2000, action: () => clickValue *= 1.2 }
        ]
    }
];
let currentEvent = null;

const achievements = [
    { 
        id: "firstClick", 
        name: "👆 Pierwszy Klik", 
        desc: "Kliknij kebab po raz pierwszy", 
        goal: 1, 
        type: "clicks", 
        unlocked: false,
        category: "Podstawowe",
        reward: "+500💰"
    },
    { 
        id: "hundredClicks", 
        name: "💯 Setka", 
        desc: "Kliknij kebab 100 razy", 
        goal: 100, 
        type: "clicks", 
        unlocked: false,
        category: "Podstawowe",
        reward: "+500💰"
    },
    { 
        id: "thousandClicks", 
        name: "🎯 Tysiąc", 
        desc: "Kliknij kebab 1000 razy", 
        goal: 1000, 
        type: "clicks", 
        unlocked: false,
        category: "Podstawowe",
        reward: "+1000💰"
    },
    { 
        id: "goldenKebab", 
        name: "🌟 Złoty", 
        desc: "Kliknij złoty kebab", 
        goal: 1, 
        type: "golden", 
        unlocked: false,
        category: "Kebaby",
        reward: "+500💰"
    },
    { 
        id: "goldenMaster", 
        name: "🌟 Mistrz Złotych", 
        desc: "Kliknij 10 złotych kebabów", 
        goal: 10, 
        type: "golden", 
        unlocked: false,
        category: "Kebaby",
        reward: "+1000💰"
    },
    { 
        id: "legendary", 
        name: "💎 Legenda", 
        desc: "Kliknij legendarnego kebaba", 
        goal: 1, 
        type: "legendary", 
        unlocked: false,
        category: "Kebaby",
        reward: "+500💰"
    },
    { 
        id: "rebirth", 
        name: "🔄 Odrodzenie", 
        desc: "Wykonaj 1 rebirth", 
        goal: 1, 
        type: "rebirths", 
        unlocked: false,
        category: "Postęp",
        reward: "+500💰"
    },
    { 
        id: "rebirthMaster", 
        name: "🔄 Mistrz Rebirthu", 
        desc: "Wykonaj 5 rebirthów", 
        goal: 5, 
        type: "rebirths", 
        unlocked: false,
        category: "Postęp",
        reward: "+1000💰"
    },
    { 
        id: "prestige", 
        name: "⭐ Prestiż", 
        desc: "Wykonaj 1 prestiż", 
        goal: 1, 
        type: "prestige", 
        unlocked: false,
        category: "Postęp",
        reward: "+500💰"
    },
    { 
        id: "restaurant", 
        name: "🏪 Restauracja", 
        desc: "Odblokuj restaurację", 
        goal: 1, 
        type: "restaurant", 
        unlocked: false,
        category: "Budynki",
        reward: "+500💰"
    },
    { 
        id: "upgradeMaster", 
        name: "⚡ Mistrz Ulepszeń", 
        desc: "Kup 10 ulepszeń", 
        goal: 10, 
        type: "upgrades", 
        unlocked: false,
        category: "Ulepszenia",
        reward: "+1000💰"
    },
    { 
        id: "pointMillion", 
        name: "💰 Milioner", 
        desc: "Zdobyj 1,000,000 punktów", 
        goal: 1000000, 
        type: "totalPoints", 
        unlocked: false,
        category: "Punkty",
        reward: "+2000💰"
    },
    { 
        id: "halloween2025", 
        name: "🎃 Mistrz Halloween 2025", 
        desc: "Weź udział w evencie Halloween 2025", 
        goal: 1, 
        type: "halloween2025", 
        unlocked: false,
        category: "Specjalne",
        reward: "+5000💰"
    }
];


const codes = {
    "KEBABGOD": { reward: () => rebirthPoints += 1, message: "🎉 Sukces: +1 punkt rebirthu! 🔄" },
	"UPDATE14": { reward: () => points += 2000, message: "🎉 Sukces: +2000 punktów! 💰" },
    "COMBO": { reward: () => { clickValue *= 2; setTimeout(() => clickValue /= 2, 60000); }, message: "🎉 Sukces: x2 kliknięcia na 1 minutę! ⚡" }
};
let usedCodes = JSON.parse(localStorage.getItem('usedCodes')) || [];

// HALLOWEEN VARIABLES
let halloweenActive = false;
let halloweenCandies = 0;
let ghostsDefeated = 0;
let halloweenQuestsCompleted = 0;
let trickOrTreatGhosts = 0;
let bossHealth = 0;
let bossMaxHealth = 0;
let halloweenItems = [];

// HALLOWEEN EVENT DATES
const HALLOWEEN_START = new Date('2025-10-11');
const HALLOWEEN_END = new Date('2025-11-01');

// HALLOWEEN SHOP ITEMS
const halloweenShopItems = [
    {
        id: "pumpkinSkin",
        name: "🎃 Skin Dyniowy",
        cost: 50,
        action: () => document.getElementById('kebabIcon').innerHTML = `<span role="img" aria-label="Kebab">🎃🍢</span>`
    },
    {
        id: "ghostSkin",
        name: "👻 Skin Duch",
        cost: 100,
        action: () => document.getElementById('kebabIcon').innerHTML = `<span role="img" aria-label="Kebab">👻🍢</span>`
    },
    {
        id: "vampireSkin",
        name: "🧛 Skin Wampir",
        cost: 150,
        action: () => document.getElementById('kebabIcon').innerHTML = `<span role="img" aria-label="Kebab">🧛🍢</span>`
    },
    {
        id: "halloweenBoost",
        name: "⚡ Boost Halloween (24h)",
        cost: 200,
        action: () => { 
            clickValue *= 1.5;
            setTimeout(() => clickValue /= 1.5, 24 * 60 * 60 * 1000);
        }
    },
    {
        id: "spookyChef",
        name: "👨‍🍳 Straszny Kucharz",
        cost: 300,
        action: () => restaurantUpgrades[0].value += 10
    }
];

// HALLOWEEN QUESTS
const halloweenQuests = [
    { id: "candies100", goal: 100, progress: 0, completed: false, reward: 50 },
    { id: "ghosts50", goal: 50, progress: 0, completed: false, reward: 100 },
    { id: "clicks666", goal: 666, progress: 0, completed: false, reward: 75 },
    { id: "bossDefeat", goal: 1, progress: 0, completed: false, reward: 200 },
    { id: "rebirthHalloween", goal: 1, progress: 0, completed: false, reward: 150 }
];

// NAPRAWIONE KODY HALLOWEEN
const halloweenCodes = {
    "HALLOWEEN2025": { reward: () => { points += 666; halloweenCandies += 50; }, message: "🎃 Sukces: +666 punktów i 50 cukierków! 🍬" },
    "STRASZNYKEBAB": { reward: () => { let orig = clickValue; clickValue *= 2; setTimeout(() => clickValue = orig, 3600000); }, message: "🎃 Sukces: x2 punkty na 1 godzinę! ⚡" },
    "DUCHYIUPIORY": { reward: () => rebirthPoints += 1, message: "🎃 Sukces: +1 punkt rebirthu! 🔄" },
    "TRICKORTREAT": { reward: () => { halloweenCandies += 100; ghostsDefeated += 10; }, message: "🎃 Sukces: +100 cukierków i +10 duchów! 👻" }
};

// HALLOWEEN KEBAB VALUES
const halloweenKebabValues = {
    pumpkin: 300,
    ghost: 500,
    vampire: 800
};

// BRAKUJĄCE FUNKCJE - DODAJ TE
function checkAchievementAvailability() {
    const now = new Date();
    const halloween2025Start = new Date('2025-10-11');
    
    achievements.forEach(achievement => {
        if (achievement.id === "halloween2025" && now < halloween2025Start) {
            achievement.hidden = true;
        }
    });
}

function getCurrentEvent() {
    const now = new Date();
    const day = now.getDay();
    const hour = now.getHours();
    
    if (day === 1 || day === 2 || (day === 3 && hour < 12)) return events[0];
    if ((day === 3 && hour >= 12) || day === 4 || (day === 5 && hour < 23)) return events[1];
    if (day === 6 || day === 0) return events[2];
    return null;
}

function getEventEndTime(event) {
    const now = new Date();
    const end = new Date();
    end.setDate(now.getDate() + ((event.endDay - now.getDay() + 7) % 7 || 7));
    end.setHours(event.endHour, 0, 0, 0);
    if (event === events[0] && now.getDay() <= 3) end.setDate(now.getDate() + (3 - now.getDay()));
    if (event === events[1] && now.getDay() <= 5) end.setDate(now.getDate() + (5 - now.getDay()));
    if (event === events[2] && now.getDay() === 6) end.setDate(now.getDate() + 1);
    return end;
}

function updateUI() {
    // UŻYJ formatNumber DLA WSZYSTKICH LICZB
    document.getElementById('points').textContent = formatNumber(points);
    document.getElementById('rebirthPoints').textContent = formatNumber(rebirthPoints);
    document.getElementById('prestigePoints').textContent = formatNumber(prestigePoints);
    document.getElementById('prestigeBonus').textContent = (prestigePoints * 10) + "%";
    document.getElementById('rebirthButton').disabled = points < 5000;
    document.getElementById('prestigeButton').disabled = rebirthPoints < 10;
    document.getElementById('totalPoints').textContent = formatNumber(totalPoints);
    document.getElementById('clickCount').textContent = formatNumber(clickCount);
    document.getElementById('goldenKebabs').textContent = formatNumber(goldenKebabsClicked);
    document.getElementById('legendaryKebabs').textContent = formatNumber(legendaryKebabsClicked);
    document.getElementById('weatherStatus').textContent = `🌤️ Pogoda: ${currentWeather}`;
    document.getElementById('dayNightStatus').textContent = isDay ? "☀️ Dzień" : "🌙 Noc";

    const restaurantButton = document.getElementById('restaurantButton');
    restaurantButton.disabled = points < 10000 && !restaurantUnlocked;
    restaurantButton.textContent = restaurantUnlocked ? "🍽️ Restauracja" : `🍽️ Restauracja (${formatNumber(10000)}💰)`;

    upgradeData.forEach((data, i) => {
        const button = document.getElementById(data.id);
        button.textContent = `🍖 ${data.name} (${formatNumber(upgradeCosts[i])}💰) [${formatNumber(upgradePurchases[i])}]`;
        button.disabled = points < upgradeCosts[i];
    });

    if (restaurantUnlocked) updateRestaurantUI();
    updateEventUI();
    checkAchievements();
    
    if (halloweenActive) {
        updateHalloweenUI();
    }
}

function showParticle(value, x, y) {
    const particle = document.createElement('div');
    particle.className = 'click-particle';
    particle.textContent = `+${formatNumber(value)}💰`;
    particle.style.left = `${x}px`;
    particle.style.top = `${y}px`;
    document.body.appendChild(particle);
    
    setTimeout(() => {
        particle.remove();
    }, 1500);
}

// Blokada przytrzymywania Entera
document.addEventListener('keydown', function(e) {
    if (e.key === 'Enter') {
        if (enterPressed) {
            e.preventDefault();
            return;
        }
        enterPressed = true;
        
        if (e.target.tagName !== 'INPUT' && e.target.tagName !== 'TEXTAREA') {
            e.preventDefault();
        }
    }
});

document.addEventListener('keyup', function(e) {
    if (e.key === 'Enter') {
        enterPressed = false;
    }
});

document.getElementById('kebab').addEventListener('click', function(e) {
    const now = Date.now();
    if (now - lastClickTime < minClickInterval) {
        return;
    }
    lastClickTime = now;
    
    const rect = this.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    
    const prestigeMultiplier = 1 + (prestigePoints * 0.1);
    let eventClickValue = clickValue * prestigeMultiplier;
    
    if (currentEvent && currentEvent.clickMultiplier) {
        eventClickValue *= currentEvent.clickMultiplier;
    }

    points += eventClickValue;
    totalPoints += eventClickValue;
    clickCount++;
    
    if (currentEvent && currentEvent.eventPointsPerClick) {
        eventPoints += currentEvent.eventPointsPerClick;
    }

    showParticle(eventClickValue, e.clientX, e.clientY);
    
    
    updateUI();
});

upgradeData.forEach((data, i) => {
    document.getElementById(data.id).addEventListener('click', function() {
        if (points >= upgradeCosts[i]) {
            points -= upgradeCosts[i];
            upgradePurchases[i]++;
            
            if (data.id === "autoClicker") {
                if (!autoClickerInterval) {
                    autoClickerInterval = setInterval(() => {
                        const prestigeMultiplier = 1 + (prestigePoints * 0.1);
                        let passivePoints = upgradePurchases[6] * prestigeMultiplier;
                        points += passivePoints;
                        totalPoints += passivePoints;
                        updateUI();
                    }, 1000);
                }
            } else {
                clickValue += data.value;
            }
            upgradeCosts[i] = Math.floor(upgradeCosts[i] * 1.5);
            updateUI();
        }
    });
});

document.getElementById('rebirthButton').addEventListener('click', function() {
    if (points >= 5000) {
        rebirthPoints += 1;
        points = 0;
        clickValue = 1;
        upgradeCosts = upgradeData.map(data => data.cost);
        upgradePurchases = upgradeData.map(() => 0);
        if (autoClickerInterval) clearInterval(autoClickerInterval);
        autoClickerInterval = null;
        restaurantUnlocked = false;
        restaurantUpgrades.forEach(upgrade => upgrade.count = 0);
        if (restaurantInterval) clearInterval(restaurantInterval);
        restaurantInterval = null;
        goldenKebabValue = 50;
        updateUI();
    }
});

document.getElementById('prestigeButton').addEventListener('click', function() {
    if (rebirthPoints >= 10) {
        prestigePoints += 1;
        rebirthPoints = 0;
        points = 0;
        clickValue = 1;
        upgradeCosts = upgradeData.map(data => data.cost);
        upgradePurchases = upgradeData.map(() => 0);
        if (autoClickerInterval) clearInterval(autoClickerInterval);
        autoClickerInterval = null;
        restaurantUnlocked = false;
        restaurantUpgrades.forEach(upgrade => upgrade.count = 0);
        if (restaurantInterval) clearInterval(restaurantInterval);
        restaurantInterval = null;
        goldenKebabValue = 50;
        updateUI();
    }
});

function spawnGoldenKebab() {
    const goldenKebab = document.getElementById('goldenKebab');
    const maxX = window.innerWidth - 50;
    const maxY = window.innerHeight - 50;
    const x = Math.random() * maxX;
    const y = Math.random() * maxY;

    goldenKebab.style.left = `${x}px`;
    goldenKebab.style.top = `${y}px`;
    goldenKebab.style.display = 'block';

    setTimeout(() => {
        if (goldenKebab.style.display !== 'none') {
            goldenKebab.style.display = 'none';
        }
    }, 4000);
}

document.getElementById('goldenKebab').addEventListener('click', function() {
    const prestigeMultiplier = 1 + (prestigePoints * 0.1);
    const value = goldenKebabValue * prestigeMultiplier;
    points += value;
    totalPoints += value;
    goldenKebabsClicked++;
    this.style.display = 'none';
    showParticle(value, parseInt(this.style.left), parseInt(this.style.top));
    if (currentEvent && currentEvent.eventPointsPerGolden) {
        eventPoints += currentEvent.eventPointsPerGolden;
    }
    updateUI();
});

function spawnLegendaryKebab() {
    const legendaryKebab = document.getElementById('legendaryKebab');
    const maxX = window.innerWidth - 50;
    const maxY = window.innerHeight - 50;
    const x = Math.random() * maxX;
    const y = Math.random() * maxY;

    legendaryKebab.style.left = `${x}px`;
    legendaryKebab.style.top = `${y}px`;
    legendaryKebab.style.display = 'block';

    setTimeout(() => {
        if (legendaryKebab.style.display !== 'none') {
            legendaryKebab.style.display = 'none';
        }
    }, 3000);
}

document.getElementById('legendaryKebab').addEventListener('click', function() {
    const prestigeMultiplier = 1 + (prestigePoints * 0.1);
    const value = legendaryKebabValue * prestigeMultiplier;
    points += value;
    totalPoints += value;
    legendaryKebabsClicked++;
    this.style.display = 'none';
    showParticle(value, parseInt(this.style.left), parseInt(this.style.top));
    updateUI();
});

function startGoldenKebabGame() {
    setInterval(() => {
        if (Math.random() < (currentEvent && currentEvent.goldenChance ? currentEvent.goldenChance : 0.05)) {
            spawnGoldenKebab();
        }
    }, 15000);

    setInterval(() => {
        if (Math.random() < 0.01) {
            spawnLegendaryKebab();
        }
    }, 30000);
}

document.getElementById('restaurantButton').addEventListener('click', function() {
    if (!restaurantUnlocked && points >= 10000) {
        points -= 10000;
        restaurantUnlocked = true;
        startRestaurantProduction();
        updateUI();
    }
    document.getElementById('restaurantModal').style.display = 'block';
});

document.getElementById('closeRestaurantModal').addEventListener('click', function() {
    document.getElementById('restaurantModal').style.display = 'none';
});

function startRestaurantProduction() {
    if (restaurantInterval) clearInterval(restaurantInterval);
    restaurantInterval = setInterval(() => {
        let chefPoints = restaurantUpgrades[0].count * restaurantUpgrades[0].value;
        if (currentEvent && currentEvent.chefMultiplier) chefPoints *= currentEvent.chefMultiplier;
        points += chefPoints;
        totalPoints += chefPoints;
        updateUI();
    }, 1000);
}

function updateRestaurantUI() {
    restaurantUpgrades.forEach(upgrade => {
        const button = document.getElementById(upgrade.id);
        const cost = upgrade.baseCost * Math.pow(2, upgrade.count);
        button.textContent = `${upgrade.name} (${formatNumber(cost)}💰) - ${upgrade.desc} [${formatNumber(upgrade.count)}]`;
        button.disabled = points < cost;
    });
}

restaurantUpgrades.forEach(upgrade => {
    document.getElementById(upgrade.id).addEventListener('click', function() {
        const cost = Math.floor(upgrade.baseCost * Math.pow(1.15, upgrade.count));
        if (points >= cost) {
            points -= cost;
            upgrade.count++;
            if (upgrade.id === "deliveryUpgrade") {
                goldenKebabValue += upgrade.value;
            }
            updateRestaurantUI();
            updateUI();
        }
    });
});

function updateEventUI() {
    currentEvent = getCurrentEvent();
    const eventProgress = document.getElementById('eventProgress');
    if (currentEvent) {
        eventProgress.style.display = 'block';
        document.getElementById('eventName').textContent = currentEvent.name;
        document.getElementById('eventPoints').textContent = formatNumber(eventPoints);

        const endTime = getEventEndTime(currentEvent);
        const timeLeft = endTime - new Date();
        const daysLeft = Math.floor(timeLeft / (1000 * 60 * 60 * 24));
        const hoursLeft = Math.floor((timeLeft % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60));
        const minutesLeft = Math.floor((timeLeft % (1000 * 60 * 60)) / (1000 * 60));
        document.getElementById('eventTime').textContent = `${daysLeft}d ${hoursLeft}h ${minutesLeft}m`;

        const maxEventPoints = Math.max(...currentEvent.shopItems.map(item => item.cost));
        const progressPercent = Math.min((eventPoints / maxEventPoints) * 100, 100);
        document.getElementById('eventProgressBar').style.width = `${progressPercent}%`;
    } else {
        eventProgress.style.display = 'none';
    }
}

document.getElementById('eventShopButton').addEventListener('click', function() {
    if (currentEvent) {
        document.getElementById('eventShopModal').style.display = 'block';
        const shopItems = document.getElementById('eventShopItems');
        shopItems.innerHTML = '';
        currentEvent.shopItems.forEach(item => {
            const button = document.createElement('button');
            button.className = 'restaurant-upgrade-btn';
            button.textContent = `${item.name} (${formatNumber(item.cost)}🏅)`;
            button.disabled = eventPoints < item.cost;
            button.addEventListener('click', function() {
                if (eventPoints >= item.cost) {
                    eventPoints -= item.cost;
                    item.action();
                    updateUI();
                }
            });
            shopItems.appendChild(button);
        });
    }
});

document.getElementById('closeEventShopModal').addEventListener('click', function() {
    document.getElementById('eventShopModal').style.display = 'none';
});

function updateEventShop() {
    const shopItems = document.getElementById('eventShopItems');
    shopItems.innerHTML = '';
    currentEvent.shopItems.forEach(item => {
        const button = document.createElement('button');
        button.className = 'event-btn';
        button.textContent = `${item.name} (${item.cost}🏅)`;
        button.disabled = eventPoints < item.cost;
        button.addEventListener('click', function() {
            if (eventPoints >= item.cost) {
                eventPoints -= item.cost;
                item.action();
                updateEventUI();
                updateUI();
            }
        });
        shopItems.appendChild(button);
    });
}

function checkAchievements() {
    let upgradesCount = upgradePurchases.reduce((a, b) => a + b, 0);

    achievements.forEach(achievement => {
        if (achievement.unlocked) return;

        let progress = 0;
        switch (achievement.type) {
            case "clicks":
                progress = clickCount;
                break;
            case "golden":
                progress = goldenKebabsClicked;
                break;
            case "legendary":
                progress = legendaryKebabsClicked;
                break;
            case "rebirths":
                progress = rebirthPoints;
                break;
            case "prestige":
                progress = prestigePoints;
                break;
            case "restaurant":
                progress = restaurantUnlocked ? 1 : 0;
                break;
            case "upgrades":
                progress = upgradesCount;
                break;
            case "totalPoints":
                progress = totalPoints;
                break;
        }

        if (progress >= achievement.goal) {
            achievement.unlocked = true;
            achievement.unlockDate = new Date().toLocaleString();
            const rewardAmount = parseInt(achievement.reward.match(/\d+/)[0]);
            points += rewardAmount;
            totalPoints += rewardAmount;
            showAchievementPopup(achievement);
            newUnlocks.push(achievement.id);
        }
    });

    updateAchievementsModal();
}

function showAchievementPopup(achievement) {
    const popup = document.getElementById('achievementPopup');
    document.getElementById('achievementTitle').textContent = achievement.name;
    document.getElementById('achievementDesc').textContent = achievement.desc;
    document.getElementById('achievementReward').textContent = achievement.reward;

    popup.style.display = 'block';
    popup.classList.add('showing');

    setTimeout(() => {
        popup.classList.add('hiding');
        setTimeout(() => {
            popup.style.display = 'none';
            popup.classList.remove('showing', 'hiding');
        }, 500);
    }, 5000);
}

document.querySelector('.achievement-close').addEventListener('click', function() {
    const popup = document.getElementById('achievementPopup');
    popup.classList.add('hiding');
    setTimeout(() => {
        popup.style.display = 'none';
        popup.classList.remove('hiding');
    }, 500); // Czas animacji slideOutRight
});

document.getElementById('achievementsButton').addEventListener('click', function() {
    document.getElementById('achievementsModal').style.display = 'block';
    updateAchievementsModal();
});

document.getElementById('closeAchievementsModal').addEventListener('click', function() {
    document.getElementById('achievementsModal').style.display = 'none';
});

function updateAchievementsModal() {
    const list = document.getElementById('achievementsList');
    list.innerHTML = '';

    const categories = {};
    achievements.forEach(ach => {
        if (!categories[ach.category]) categories[ach.category] = [];
        categories[ach.category].push(ach);
    });

    Object.keys(categories).forEach(category => {
        const categoryHeader = document.createElement('div');
        categoryHeader.className = 'achievement-category';
        categoryHeader.textContent = category;
        list.appendChild(categoryHeader);

        categories[category].forEach(achievement => {
            const item = document.createElement('div');
            item.className = `achievement-item ${achievement.unlocked ? 'unlocked' : ''}`;
            if (newUnlocks.includes(achievement.id)) {
                item.classList.add('new-unlock');
                newUnlocks = newUnlocks.filter(id => id !== achievement.id);
            }
            item.innerHTML = `
                <div class="achievement-icon">${achievement.name.split(' ')[0]}</div>
                <div class="achievement-content">
                    <div class="achievement-title">${achievement.name}</div>
                    <div class="achievement-desc">${achievement.desc}</div>
                    <div class="achievement-reward">Nagroda: ${achievement.reward}</div>
                    ${achievement.unlocked ? `<div class="achievement-date">Odblokowano: ${achievement.unlockDate}</div>` : ''}
                </div>
            `;
            list.appendChild(item);
        });
    });

    const unlockedCount = achievements.filter(a => a.unlocked).length;
    const total = achievements.length;
    document.getElementById('achievementsUnlocked').textContent = `${unlockedCount}/${total}`;
    document.getElementById('achievementsProgressFill').style.width = `${(unlockedCount / total) * 100}%`;
    document.getElementById('achievementsProgressText').textContent = `${Math.round((unlockedCount / total) * 100)}%`;
}

function showAchievementPopup(achievement) {
    const popup = document.getElementById('achievementPopup');
    const popupName = document.getElementById('achievementPopupName');
    
    console.log('Achievement popup:', popup);
    console.log('Achievement popup name element:', popupName);
    
    if (!popup) {
        console.error('❌ Achievement popup not found!');
        return;
    }
    
    if (!popupName) {
        console.error('❌ Achievement popup name element not found!');
        return;
    }
    
    // Ustaw nazwę osiągnięcia
    popupName.textContent = achievement.name;
    
    // Pokaż popup
    popup.style.display = 'block';
    console.log('✅ Achievement popup shown:', achievement.name);
    
    // Automatyczne ukrywanie po 5 sekundach
    setTimeout(() => {
        if (popup.style.display !== 'none') {
            popup.classList.add('hiding');
            setTimeout(() => {
                popup.style.display = 'none';
                popup.classList.remove('hiding');
            }, 500);
        }
    }, 5000);
}

// NAPRAWIONY EVENT LISTENER DLA ZAMYKANIA ACHIEVEMENT POPUP
const achievementClose = document.querySelector('.achievement-close');
if (achievementClose) {
    achievementClose.addEventListener('click', function() {
        const popup = document.getElementById('achievementPopup');
        if (popup) {
            popup.classList.add('hiding');
            setTimeout(() => {
                popup.style.display = 'none';
                popup.classList.remove('hiding');
            }, 500);
        }
    });
} else {
    console.warn('⚠️ Achievement close button not found');
}

// NAPRAWIONY RESET GRY
document.getElementById('resetButton').addEventListener('click', function() {
    if (confirm("❓ Czy na pewno zresetować grę? Wszystkie postępy przepadną! 🗑️")) {
        resetGame();
    }
});

function resetGame() {
    console.log('🔄 Resetting game...');
    
    // Reset wszystkich zmiennych
    points = 0;
    clickValue = 1;
    rebirthPoints = 0;
    prestigePoints = 0;
    clickCount = 0;
    totalPoints = 0;
    goldenKebabsClicked = 0;
    legendaryKebabsClicked = 0;
    
    // Reset ulepszeń
    upgradeCosts = upgradeData.map(data => data.cost);
    upgradePurchases = upgradeData.map(() => 0);
    
    // Reset restauracji
    restaurantUnlocked = false;
    restaurantUpgrades.forEach(upgrade => upgrade.count = 0);
    goldenKebabValue = 50;
    
    // Reset eventów
    eventPoints = 0;
    
    // Reset achievementów
    achievements.forEach(achievement => {
        achievement.unlocked = false;
        achievement.unlockDate = undefined;
    });
    newUnlocks = [];
    
    // Reset Halloween
    halloweenCandies = 0;
    ghostsDefeated = 0;
    halloweenQuestsCompleted = 0;
    bossHealth = 0;
    halloweenQuests.forEach(quest => {
        quest.progress = 0;
        quest.completed = false;
    });
    
    // Reset kodów
    usedCodes = [];
    
    // Wyczyść interwały
    if (autoClickerInterval) {
        clearInterval(autoClickerInterval);
        autoClickerInterval = null;
    }
    if (restaurantInterval) {
        clearInterval(restaurantInterval);
        restaurantInterval = null;
    }
    
    // Reset ikony kebaba
    document.getElementById('kebabIcon').innerHTML = `<span role="img" aria-label="Kebab">🌯</span>`;
    
    // Wyczyść localStorage
    localStorage.clear();
    
    // Odśwież UI
    updateUI();
    
    console.log('✅ Game reset complete!');
    

}


// NAPRAWIONY SYSTEM KODÓW - POPRAWNA NAZWA redeemCodeButton
document.getElementById('redeemCodeButton').addEventListener('click', function() {
    const codeInput = document.getElementById('codeInput').value.trim().toUpperCase();
    const codeMessage = document.getElementById('codeMessage');
    codeMessage.classList.remove('success', 'error');

    console.log('Sprawdzam kod:', codeInput); // Debug
    console.log('Dostępne kody Halloween:', Object.keys(halloweenCodes)); // Debug
    console.log('Dostępne zwykłe kody:', Object.keys(codes)); // Debug
    console.log('Użyte kody:', usedCodes); // Debug

    if (!codeInput) {
        codeMessage.textContent = "❌ Wpisz kod!";
        codeMessage.classList.add('error');
        return;
    }

    // Sprawdź kody halloween (jeśli event jest aktywny)
    if (halloweenActive && halloweenCodes[codeInput]) {
        console.log('Znaleziono kod Halloween:', codeInput); // Debug
        const code = halloweenCodes[codeInput];
        if (usedCodes.includes(codeInput)) {
            codeMessage.textContent = "❌ Kod już użyty!";
            codeMessage.classList.add('error');
            return;
        }
        code.reward();
        usedCodes.push(codeInput);
        localStorage.setItem('usedCodes', JSON.stringify(usedCodes));
        codeMessage.textContent = code.message;
        codeMessage.classList.add('success');
        document.getElementById('codeInput').value = '';
        updateUI();
        if (halloweenActive) updateHalloweenUI();
        return;
    }

    // Sprawdź zwykłe kody
    const code = codes[codeInput];
    if (!code) {
        codeMessage.textContent = "❌ Nieprawidłowy kod!";
        codeMessage.classList.add('error');
        return;
    }
    if (usedCodes.includes(codeInput)) {
        codeMessage.textContent = "❌ Kod już użyty!";
        codeMessage.classList.add('error');
        return;
    }

    code.reward();
    usedCodes.push(codeInput);
    localStorage.setItem('usedCodes', JSON.stringify(usedCodes));
    codeMessage.textContent = code.message;
    codeMessage.classList.add('success');
    document.getElementById('codeInput').value = '';
    updateUI();
});

// Pozwól na Enter tylko w polu kodu
document.getElementById('codeInput').addEventListener('keydown', function(e) {
    if (e.key === 'Enter') {
        document.getElementById('redeemCodeButton').click();
    }
});

// Zamykanie modalów po kliknięciu poza nimi
window.addEventListener('click', function(event) {
    if (event.target === document.getElementById('restaurantModal')) {
        document.getElementById('restaurantModal').style.display = 'none';
    }
    if (event.target === document.getElementById('eventShopModal')) {
        document.getElementById('eventShopModal').style.display = 'none';
    }
    if (event.target === document.getElementById('achievementsModal')) {
        document.getElementById('achievementsModal').style.display = 'none';
    }
    if (event.target === document.getElementById('challengesModal')) {
        document.getElementById('challengesModal').style.display = 'none';
    }
    if (event.target === document.getElementById('newsModal')) {
        document.getElementById('newsModal').style.display = 'none';
    }
    if (event.target === document.getElementById('halloweenShopModal')) {
        document.getElementById('halloweenShopModal').style.display = 'none';
    }
});

function startWeatherCycle() {
    setInterval(() => {
        const weatherTypes = ["Słonecznie", "Deszcz", "Mróz"];
        currentWeather = weatherTypes[Math.floor(Math.random() * weatherTypes.length)];
        updateUI();
    }, 300000);
}

function startDayNightCycle() {
    setInterval(() => {
        isDay = !isDay;
        updateUI();
    }, 600000);
}

// HALLOWEEN FUNCTIONS
function checkHalloweenEvent() {
    const now = new Date();
    console.log('Current date:', now);
    console.log('Halloween start:', HALLOWEEN_START);
    console.log('Halloween end:', HALLOWEEN_END);
    halloweenActive = now >= HALLOWEEN_START && now <= HALLOWEEN_END;
    console.log('Halloween active:', halloweenActive);
    
    if (halloweenActive) {
        console.log('Starting Halloween event...');
        document.getElementById('halloweenEvent').style.display = 'block';
        document.body.classList.add('halloween-night');
        startHalloweenEvent();
    } else {
        console.log('Halloween event not active.');
        document.getElementById('halloweenEvent').style.display = 'none';
        document.body.classList.remove('halloween-night');
    }
}

function startHalloweenEvent() {
    // Spawn duchów co 30 sekund
    setInterval(spawnTrickOrTreatGhost, 30000);
    
    // Spawn halloween kebabów co 45 sekund
    setInterval(spawnHalloweenKebab, 45000);
    
    // Sprawdź czy boss może się pojawić
    setInterval(checkBossSpawn, 60000);
    
    updateHalloweenUI();
}

function checkBossSpawn() {
    if (halloweenQuestsCompleted >= 3 && bossHealth <= 0) {
        spawnBoss();
    }
}

function spawnBoss() {
    bossMaxHealth = 10000;
    bossHealth = bossMaxHealth;
    document.getElementById('halloweenBoss').style.display = 'block';
    updateBossUI();
}

document.getElementById('attackBoss').addEventListener('click', function() {
    if (bossHealth > 0) {
        const damage = clickValue * (1 + prestigePoints * 0.1);
        bossHealth = Math.max(0, bossHealth - damage);
        
        if (bossHealth <= 0) {
            // Pokonano bossa
            const reward = 1000;
            points += reward;
            halloweenCandies += 200;
            halloweenQuests[3].progress = 1;
            checkHalloweenQuests();
            
            document.getElementById('halloweenBoss').style.display = 'none';
            showParticle(reward, window.innerWidth/2, window.innerHeight/2);
        }
        
        updateBossUI();
        updateUI();
    }
});

function updateBossUI() {
    const healthPercent = (bossHealth / bossMaxHealth) * 100;
    document.getElementById('bossHealthBar').style.width = `${healthPercent}%`;
    document.getElementById('bossHealthText').textContent = `${Math.floor(bossHealth)}/${Math.floor(bossMaxHealth)}`;
}

function spawnHalloweenKebab() {
    if (!halloweenActive) return;
    
    const kebabTypes = ['pumpkin', 'ghost', 'vampire'];
    const randomType = kebabTypes[Math.floor(Math.random() * kebabTypes.length)];
    const kebab = document.getElementById(`${randomType}Kebab`);
    
    const maxX = window.innerWidth - 50;
    const maxY = window.innerHeight - 50;
    const x = Math.random() * maxX;
    const y = Math.random() * maxY;

    kebab.style.left = `${x}px`;
    kebab.style.top = `${y}px`;
    kebab.style.display = 'block';
    
    setTimeout(() => {
        if (kebab.style.display !== 'none') {
            kebab.style.display = 'none';
        }
    }, 4000);
}

function spawnTrickOrTreatGhost() {
    if (!halloweenActive) return;
    
    const ghost = document.createElement('div');
    ghost.className = 'trick-or-treat-ghost';
    ghost.innerHTML = '👻';
    ghost.style.left = `${Math.random() * (window.innerWidth - 50)}px`;
    ghost.style.top = `${Math.random() * (window.innerHeight - 50)}px`;
    
    ghost.addEventListener('click', function() {
        const isTrick = Math.random() < 0.3; // 30% szans na psikusa
        
        if (isTrick) {
            // Psikus - mały debuff
            clickValue = Math.max(1, clickValue * 0.9);
            showParticle(-50, parseInt(ghost.style.left), parseInt(ghost.style.top));
        } else {
            // Cukierek - nagroda
            const candyReward = 10 + Math.floor(Math.random() * 20);
            halloweenCandies += candyReward;
            showParticle(candyReward, parseInt(ghost.style.left), parseInt(ghost.style.top));
        }
        
        ghostsDefeated++;
        checkHalloweenQuests();
        ghost.remove();
        updateUI();
    });
    
    document.body.appendChild(ghost);
    
    setTimeout(() => {
        if (ghost.parentNode) {
            ghost.remove();
        }
    }, 5000);
}

['pumpkin', 'ghost', 'vampire'].forEach(type => {
    document.getElementById(`${type}Kebab`).addEventListener('click', function() {
        const prestigeMultiplier = 1 + (prestigePoints * 0.1);
        const value = halloweenKebabValues[type] * prestigeMultiplier;
        
        points += value;
        totalPoints += value;
        halloweenCandies += 20;
        
        showParticle(value, parseInt(this.style.left), parseInt(this.style.top));
        this.style.display = 'none';
        updateUI();
    });
});

function checkHalloweenQuests() {
    halloweenQuests[0].progress = halloweenCandies;
    halloweenQuests[1].progress = ghostsDefeated;
    halloweenQuests[2].progress = clickCount;
    
    let completed = 0;
    halloweenQuests.forEach(quest => {
        if (!quest.completed && quest.progress >= quest.goal) {
            quest.completed = true;
            halloweenCandies += quest.reward;
            completed++;
        }
    });
    
    halloweenQuestsCompleted = halloweenQuests.filter(q => q.completed).length;
}

function updateHalloweenUI() {
    if (!halloweenActive) return;
    
    const now = new Date();
    const timeLeft = HALLOWEEN_END - now;
    const daysLeft = Math.floor(timeLeft / (1000 * 60 * 60 * 24));
    const hoursLeft = Math.floor((timeLeft % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60));
    
    document.getElementById('halloweenTimeLeft').textContent = `${daysLeft}d ${hoursLeft}h`;
    document.getElementById('candies').textContent = formatNumber(halloweenCandies);
    document.getElementById('halloweenQuests').textContent = `${halloweenQuestsCompleted}/5`;
    document.getElementById('candyCount').textContent = formatNumber(halloweenCandies);
    document.getElementById('ghostsDefeated').textContent = formatNumber(ghostsDefeated);
    
    const progressPercent = (halloweenQuestsCompleted / 5) * 100;
    document.getElementById('halloweenProgressBar').style.width = `${progressPercent}%`;
}

document.getElementById('halloweenShopButton').addEventListener('click', function() {
    document.getElementById('halloweenShopModal').style.display = 'block';
    updateHalloweenShop();
});

document.getElementById('closeHalloweenShop').addEventListener('click', function() {
    document.getElementById('halloweenShopModal').style.display = 'none';
});

function updateHalloweenShop() {
    const shopItems = document.getElementById('halloweenShopItems');
    shopItems.innerHTML = '';
    
    halloweenShopItems.forEach(item => {
        const button = document.createElement('button');
        button.className = 'halloween-btn';
        button.textContent = `${item.name} (${formatNumber(item.cost)}🍬)`;
        button.disabled = halloweenCandies < item.cost;
        button.addEventListener('click', function() {
            if (halloweenCandies >= item.cost) {
                halloweenCandies -= item.cost;
                item.action();
                updateHalloweenUI();
                updateUI();
            }
        });
        shopItems.appendChild(button);
    });
}

function saveHalloweenData() {
    localStorage.setItem('halloweenCandies', halloweenCandies);
    localStorage.setItem('ghostsDefeated', ghostsDefeated);
    localStorage.setItem('halloweenQuestsCompleted', halloweenQuestsCompleted);
    localStorage.setItem('halloweenQuests', JSON.stringify(halloweenQuests));
    localStorage.setItem('bossHealth', bossHealth);
}

function loadHalloweenData() {
    halloweenCandies = parseInt(localStorage.getItem('halloweenCandies')) || 0;
    ghostsDefeated = parseInt(localStorage.getItem('ghostsDefeated')) || 0;
    halloweenQuestsCompleted = parseInt(localStorage.getItem('halloweenQuestsCompleted')) || 0;
    bossHealth = parseInt(localStorage.getItem('bossHealth')) || 0;
    
    const savedQuests = JSON.parse(localStorage.getItem('halloweenQuests'));
    if (savedQuests) {
        halloweenQuests.forEach((quest, index) => {
            if (savedQuests[index]) {
                quest.progress = savedQuests[index].progress;
                quest.completed = savedQuests[index].completed;
            }
        });
    }
}

window.onload = function() {
    console.log('1. Window loaded - starting initialization');
    
    points = parseFloat(localStorage.getItem('points')) || 0;
    clickValue = parseInt(localStorage.getItem('clickValue')) || 1;
    rebirthPoints = parseInt(localStorage.getItem('rebirthPoints')) || 0;
    prestigePoints = parseInt(localStorage.getItem('prestigePoints')) || 0;
    clickCount = parseInt(localStorage.getItem('clickCount')) || 0;
    totalPoints = parseFloat(localStorage.getItem('totalPoints')) || 0;
    goldenKebabsClicked = parseInt(localStorage.getItem('goldenKebabsClicked')) || 0;
    legendaryKebabsClicked = parseInt(localStorage.getItem('legendaryKebabsClicked')) || 0;
    upgradeCosts = JSON.parse(localStorage.getItem('upgradeCosts')) || upgradeData.map(data => data.cost);
    upgradePurchases = JSON.parse(localStorage.getItem('upgradePurchases')) || upgradeData.map(() => 0);
    restaurantUnlocked = JSON.parse(localStorage.getItem('restaurantUnlocked')) || false;
    restaurantUpgrades[0].count = parseInt(localStorage.getItem('chefCount')) || 0;
    restaurantUpgrades[1].count = parseInt(localStorage.getItem('waiterCount')) || 0;
    restaurantUpgrades[2].count = parseInt(localStorage.getItem('deliveryCount')) || 0;
    goldenKebabValue = 50 + (restaurantUpgrades[2].count * restaurantUpgrades[2].value);
    eventPoints = parseInt(localStorage.getItem('eventPoints')) || 0;
    usedCodes = JSON.parse(localStorage.getItem('usedCodes')) || [];
    newUnlocks = [];
    
    const savedAchievements = JSON.parse(localStorage.getItem('achievements'));
    if (savedAchievements) {
        achievements.forEach((achievement, index) => {
            if (savedAchievements[index]) {
                achievement.unlocked = savedAchievements[index].unlocked;
                achievement.unlockDate = savedAchievements[index].unlockDate;
            }
        });
    }

    console.log('2. Data loaded, setting up intervals');
    
    // Load Halloween data
    console.log('3.5. Loading Halloween data');
    loadHalloweenData();
    checkHalloweenEvent();
    checkAchievementAvailability();

    if (upgradePurchases[6] > 0 && !autoClickerInterval) {
        autoClickerInterval = setInterval(() => {
            const prestigeMultiplier = 1 + (prestigePoints * 0.1);
            let passivePoints = upgradePurchases[6] * prestigeMultiplier;
            points += passivePoints;
            totalPoints += passivePoints;
            updateUI();
        }, 1000);
    }
    if (restaurantUnlocked) startRestaurantProduction();

    startWeatherCycle();
    startDayNightCycle();
    startGoldenKebabGame();
    updateUI();
    
    // POKAŻ NEWS MODAL
    console.log('3. Showing news modal');
    setTimeout(function() {
        showNewsModal();
    }, 1000);
    
    console.log('4. Initialization complete');
};

window.onbeforeunload = function() {
    localStorage.setItem('points', points);
    localStorage.setItem('clickValue', clickValue);
    localStorage.setItem('rebirthPoints', rebirthPoints);
    localStorage.setItem('prestigePoints', prestigePoints);
    localStorage.setItem('clickCount', clickCount);
    localStorage.setItem('totalPoints', totalPoints);
    localStorage.setItem('goldenKebabsClicked', goldenKebabsClicked);
    localStorage.setItem('legendaryKebabsClicked', legendaryKebabsClicked);
    localStorage.setItem('upgradeCosts', JSON.stringify(upgradeCosts));
    localStorage.setItem('upgradePurchases', JSON.stringify(upgradePurchases));
    localStorage.setItem('restaurantUnlocked', JSON.stringify(restaurantUnlocked));
    localStorage.setItem('chefCount', restaurantUpgrades[0].count);
    localStorage.setItem('waiterCount', restaurantUpgrades[1].count);
    localStorage.setItem('deliveryCount', restaurantUpgrades[2].count);
    localStorage.setItem('eventPoints', eventPoints);
    localStorage.setItem('usedCodes', JSON.stringify(usedCodes));
    localStorage.setItem('achievements', JSON.stringify(achievements));
    
    saveHalloweenData();
};

document.getElementById('closeModal').addEventListener('click', function() {
    document.getElementById('newsModal').style.display = 'none';
});

window.addEventListener('click', function(event) {
    if (event.target === document.getElementById('newsModal')) document.getElementById('newsModal').style.display = 'none';
});

updateUI();