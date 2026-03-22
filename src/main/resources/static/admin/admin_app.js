let teamsData = [];

window.onload = async () => {
    await fetchTeamsData();
};

async function fetchTeamsData() {
    try {
        // 💡 일반 참가자용이 아닌 어드민 전용 쌩얼(?) 데이터 API 호출
        const response = await fetch('/api/admin/teams');
        teamsData = await response.json();
        renderDashboard();
    } catch (error) {
        console.error('데이터 로드 실패:', error);
    }
}

function renderDashboard() {
    const dashboard = document.getElementById('dashboard');
    dashboard.innerHTML = '';
    teamsData.forEach((team, index) => {
        const card = document.createElement('div');
        card.className = 'team-card';
        card.onclick = () => openModal(index);
        card.innerHTML = `
            <div class="admin-card-actions">
                <button onclick="shuffleTeam(${team.id}, event)" title="이 조만 빙고판 셔플" class="btn btn-orange btn-sm">🎲</button>
                <button onclick="deleteTeam(${team.id}, event)" title="조 삭제" class="btn btn-red btn-sm">X</button>
            </div>
            <h3>${team.name}</h3>
            <div class="stats">
                <p>🔥 빙고: <strong>${team.bingoCount}줄</strong></p>
                <p>🚀 진행률: <strong>${team.progressRate}%</strong></p>
                <p>💯 총점: <strong style="color: #e74c3c;">${team.totalScore}점</strong></p>
            </div>
            <div class="progress-bar-bg">
                <div class="progress-bar-fill red" style="width: ${team.progressRate}%;"></div>
            </div>
        `;
        dashboard.appendChild(card);
    });
}

function openModal(teamIndex) {
    const team = teamsData[teamIndex];
    document.getElementById('modal-title').innerText = `${team.name} 빙고판 (관리자)`;
    document.getElementById('modal-bingo-count').innerText = `🔥 빙고: ${team.bingoCount}줄`;
    document.getElementById('modal-progress').innerText = `🚀 진행률: ${team.progressRate}%`;
    document.getElementById('modal-score').innerText = `💯 총점: ${team.totalScore}점`;

    const board = document.getElementById('bingo-board');
    board.innerHTML = '';

    team.cells.forEach(cell => {
        const cellDiv = document.createElement('div');
        cellDiv.className = 'bingo-cell admin-clickable';
        const contentSpan = document.createElement('span');

        if (!cell.revealed) {
            cellDiv.classList.add('admin-locked-cell');
            let dateStr = cell.revealDate ? cell.revealDate.substring(5) : "미정";
            contentSpan.innerHTML = `<span class="admin-locked-badge">🔒 ${dateStr} 해금</span>${cell.missionContent}`;
        } else {
            contentSpan.innerText = cell.missionContent;
        }

        cellDiv.appendChild(contentSpan);

        if (cell.completed) {
            cellDiv.classList.add('completed');
        }

        cellDiv.onclick = async () => { await toggleCellStatus(cell.id, teamIndex); };
        board.appendChild(cellDiv);
    });

    document.getElementById('modal-overlay').classList.remove('hidden');
}

async function toggleCellStatus(cellId, teamIndex) {
    try {
        const response = await fetch(`/api/admin/cells/${cellId}/toggle`, { method: 'POST' });
        if (response.ok) {
            await fetchTeamsData();
            openModal(teamIndex);
        } else if (response.status === 403) {
            alert('로그인 세션이 만료되었습니다.');
            window.location.href = '/admin/login.html';
        }
    } catch (error) {
        console.error('API 호출 에러:', error);
    }
}

function closeModal() {
    document.getElementById('modal-overlay').classList.add('hidden');
}

document.getElementById('modal-overlay').addEventListener('click', function(e) {
    if (e.target === this) closeModal();
});

async function addTeams() {
    const count = parseInt(document.getElementById('team-count').value);
    if (!count || count <= 0) { alert('생성할 조의 개수를 입력하세요!'); return; }

    try {
        const res = await fetch('/api/admin/teams/add', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ count: count })
        });

        const msg = await res.text();
        alert(msg);
        if (res.ok) {
            document.getElementById('team-count').value = '';
            fetchTeamsData();
        }
    } catch (error) {
        console.error(error);
        alert('조 생성 중 오류가 발생했습니다.');
    }
}

async function bulkUploadMissions() {
    const rawData = document.getElementById('bulk-missions').value;
    if (!rawData.trim()) { alert('엑셀 데이터를 붙여넣어 주세요!'); return; }

    const rows = rawData.trim().split('\n');
    const missions = [];

    for (let i = 0; i < rows.length; i++) {
        const columns = rows[i].split('\t');
        if (columns.length < 3) continue;

        missions.push({
            content: columns[0].trim(),
            score: parseInt(columns[1].trim()) || 0,
            revealDate: columns[2].trim()
        });
    }

    if (missions.length === 0) {
        alert('인식 가능한 미션 데이터가 없습니다. (형식: 내용[탭]점수[탭]날짜)');
        return;
    }

    try {
        const res = await fetch('/api/admin/missions/bulk', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(missions)
        });

        const msg = await res.text();
        alert(msg);
        if (res.ok) {
            document.getElementById('bulk-missions').value = '';
        }
    } catch (error) {
        console.error(error);
        alert('미션 등록 중 오류가 발생했습니다.');
    }
}

async function deleteTeam(teamId, event) {
    event.stopPropagation();
    if(!confirm("정말 이 조를 삭제하시겠습니까?")) return;

    try {
        const res = await fetch(`/api/admin/teams/${teamId}`, { method: 'DELETE' });
        if (res.ok) {
            alert("삭제 완료!");
            fetchTeamsData();
        } else {
            alert("삭제 실패!");
        }
    } catch (e) { console.error(e); }
}

async function shuffleTeam(teamId, event) {
    event.stopPropagation();
    if(!confirm("이 조의 빙고판을 새롭게 셔플하시겠습니까? (기존 진행도는 초기화됩니다)")) return;

    try {
        const res = await fetch(`/api/admin/teams/${teamId}/shuffle`, { method: 'POST' });
        const msg = await res.text();
        alert(msg);
        if (res.ok) fetchTeamsData();
    } catch (e) { console.error(e); }
}