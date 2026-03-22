window.onload = async () => {
    await fetchMissions();
};

// 💡 미션 목록 불러와서 표 그리기 & 25개 초과 방지 Lock
async function fetchMissions() {
    try {
        const res = await fetch('/api/admin/missions');
        if (!res.ok) {
            if(res.status === 403) { alert("로그인이 필요합니다."); window.location.href="login.html"; return; }
            throw new Error('목록 조회 실패');
        }

        const missions = await res.json();
        const container = document.getElementById('mission-list-container');
        const bulkSection = document.getElementById('bulk-insert-section');

        // 🔥 핵심 방어 로직: 25개가 꽉 찼으면 추가 등록 창을 아예 숨겨버림!
        if (missions.length >= 25) {
            bulkSection.style.display = 'none';
        } else {
            bulkSection.style.display = 'block';
        }

        if (missions.length === 0) {
            container.innerHTML = '<p style="text-align:center; color:#7f8c8d; margin-top:20px; padding: 20px; background: #ecf0f1; border-radius: 8px;">아직 등록된 빙고 미션이 없습니다. 위에서 일괄 등록을 진행해 주세요.</p>';
            return;
        }

        let html = `
            <table class="admin-table">
                <thead>
                    <tr>
                        <th class="center" style="width: 50px;">ID</th>
                        <th>미션 내용</th>
                        <th style="width: 80px;">점수</th>
                        <th style="width: 140px;">해금일</th>
                        <th class="center" style="width: 80px;">관리</th>
                    </tr>
                </thead>
            <tbody>`;

        missions.forEach(m => {
            html += `
            <tr>
                <td class="center">${m.id}</td>
                <td><input type="text" id="m-content-${m.id}" value="${m.content}" class="admin-input-full" style="margin:0;"></td>
                <td><input type="number" id="m-score-${m.id}" value="${m.score}" class="admin-input-full" style="margin:0;"></td>
                <td><input type="date" id="m-date-${m.id}" value="${m.revealDate}" class="admin-input-full" style="margin:0;"></td>
                <td class="center">
                    <button onclick="updateMission(${m.id})" class="btn btn-blue btn-sm">수정</button>
                </td>
             </tr>
        `;
        });
        html += `</tbody></table>`;
        container.innerHTML = html;
        html += `</tbody></table>`;
        container.innerHTML = html;

    } catch (e) { console.error(e); }
}

// 💡 미션 일괄 등록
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

    if (missions.length === 0) { alert('인식 가능한 데이터가 없습니다.'); return; }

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
            fetchMissions(); // 💡 25개가 찼다면 여기서 표가 렌더링되면서 입력창이 싹 사라집니다!
        }
    } catch (error) { console.error(error); alert('등록 중 오류 발생'); }
}

// 💡 미션 개별 수정
async function updateMission(id) {
    const content = document.getElementById(`m-content-${id}`).value;
    const score = document.getElementById(`m-score-${id}`).value;
    const revealDate = document.getElementById(`m-date-${id}`).value;

    if (!content || !revealDate) { alert('내용과 해금일을 입력해주세요.'); return; }

    try {
        const res = await fetch(`/api/admin/missions/${id}`, {
            method: 'PUT',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ content, score: parseInt(score), revealDate })
        });

        const msg = await res.text();
        alert(msg);
        if (res.ok) fetchMissions();
    } catch (e) { console.error(e); }
}