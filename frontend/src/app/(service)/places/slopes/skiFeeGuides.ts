type FeeTable = {
  title: string;
  columns: string[];
  rows: [label: string, ...amounts: number[]][];
};

export type SkiFeeGuide = {
  season?: string;
  sources: { label: string; url: string }[];
  tables?: FeeTable[];
  note?: string;
};

const age = ['대인', '소인'];
const byDayAndAge = ['평일 대인', '평일 소인', '주말 대인', '주말 소인'];
const sameRate = ['정상가'];

export const skiFeeGuides: Record<string, SkiFeeGuide> = {
  'yongpyong.co.kr': {
    season: '26/27 시즌',
    sources: [
      { label: '리프트권', url: 'https://www.yongpyong.co.kr/mobile/kor/skiNboard/charge/lift.do' },
      { label: '장비·의류', url: 'https://www.yongpyong.co.kr/mobile/kor/skiNboard/charge/equipment.do' },
    ],
    tables: [
      { title: '리프트권', columns: age, rows: [
        ['4시간권', 79000, 69000], ['6시간권', 89000, 79000], ['8시간권', 99000, 89000],
      ] },
      { title: '스키·보드 세트 대여', columns: age, rows: [
        ['4시간', 44000, 39000], ['6시간', 49000, 44000], ['8시간', 54000, 49000], ['연일권 · 20시간', 108000, 98000],
      ] },
      { title: '의류 대여', columns: ['한 벌', '상의 또는 하의'], rows: [
        ['오전·오후·야간 중 한 타임', 22000, 17000], ['주간', 33000, 22000], ['주간 + 야간', 50000, 38000],
      ] },
    ],
    note: '소인 리프트권은 초등학생 이하에게 적용돼요.',
  },
  'mdysresort.com': {
    sources: [{ label: '리프트·대여', url: 'https://www.mdysresort.com/ski/charge.asp' }],
    tables: [
      { title: '리프트권', columns: byDayAndAge, rows: [
        ['3시간권', 63000, 50000, 77000, 61000], ['4시간권', 73000, 58000, 87000, 69000],
        ['6시간권', 83000, 66000, 97000, 77000],
      ] },
      { title: '리프트권 + 곤도라', columns: byDayAndAge, rows: [
        ['3시간권', 73000, 58000, 87000, 69000], ['4시간권', 85000, 68000, 99000, 79000],
        ['6시간권', 98000, 78000, 112000, 89000],
      ] },
      { title: '스키·보드 세트 대여', columns: age, rows: [
        ['4시간', 33000, 27000], ['6시간', 38000, 30000], ['2일', 60000, 45000], ['3일', 87000, 65000],
      ] },
      { title: '의류·헬멧', columns: sameRate, rows: [
        ['의류 세트 · 4시간', 21000], ['의류 세트 · 6시간', 24000], ['헬멧 · 1일 1회', 7000],
      ] },
    ],
    note: '리프트권 보증금 1,000원 별도예요.',
  },
  'alpensia.com': {
    season: '26/27 시즌',
    sources: [
      { label: '리프트권', url: 'https://www.alpensia.com/ski/use-cost-lift.do' },
      { label: '장비·의류', url: 'https://www.alpensia.com/ski/use-cost-rental.do' },
    ],
    tables: [
      { title: '리프트권', columns: age, rows: [
        ['오전권·오후권', 59000, 48000], ['야간권', 46000, 35000], ['주간권·후야권', 76000, 57000],
      ] },
      { title: '스키·보드 세트 대여', columns: age, rows: [
        ['오전·오후·야간 중 한 타임', 32000, 26000], ['주간·후야', 40000, 31000], ['당일권', 50000, 40000],
      ] },
      { title: '의류·헬멧', columns: sameRate, rows: [
        ['의류 세트 · 반일', 20000], ['의류 세트 · 주간·후야', 30000], ['의류 세트 · 당일', 35000], ['헬멧 · 당일권', 5000],
      ] },
    ],
    note: '공식 안내의 야간 운영 기간은 2026년 12월 19일~2027년 2월 13일이에요.',
  },
  'edenvalley.co.kr': {
    sources: [{ label: '동계시즌 요금', url: 'https://www.edenvalley.co.kr/Ski/View.asp?location=01-2' }],
  },
  'elysian.co.kr': {
    sources: [{ label: '리프트·렌탈 이용요금', url: 'https://www.elysian.co.kr/about-gangchon/ski?backpath=homeg' }],
    tables: [
      { title: '리프트권', columns: byDayAndAge, rows: [
        ['3시간권', 70000, 57000, 86000, 69000], ['4시간권', 75000, 61000, 91000, 73000],
        ['6시간권', 85000, 69000, 101000, 81000],
      ] },
      { title: '장비 세트 대여', columns: age, rows: [
        ['일반 · 4시간 이하', 33000, 30000], ['일반 · 4시간 초과', 38000, 35000],
        ['프리미엄 · 4시간 이하', 43000, 35000], ['프리미엄 · 4시간 초과', 48000, 45000],
      ] },
      { title: '의류 대여', columns: ['세트', '부분'], rows: [
        ['4시간 이하', 25000, 20000], ['4시간 초과', 30000, 25000],
      ] },
      { title: '헬멧 대여', columns: age, rows: [
        ['4시간 이하', 5000, 3000], ['4시간 초과', 8000, 5000],
      ] },
    ],
  },
  'o2resort.com': {
    sources: [{ label: '스키 종합요금', url: 'https://www.o2resort.com/new_m/totalPrice_skiLift.jsp' }],
    tables: [
      { title: '리프트권', columns: byDayAndAge, rows: [
        ['반일권', 55000, 37000, 65000, 47000], ['주간권', 72000, 50000, 82000, 60000],
      ] },
      { title: '스키·보드 세트 대여', columns: byDayAndAge, rows: [
        ['반일권', 24000, 20000, 26000, 22000], ['주간권', 31000, 25000, 33000, 27000],
      ] },
      { title: '스키·보드복 대여', columns: sameRate, rows: [['반일권', 21000], ['주간권', 26000]] },
    ],
  },
  'jisanresort.co.kr': {
    sources: [{ label: '리프트·렌탈 종합요금', url: 'https://jisanresort.co.kr/w2/ski/use/rental.asp' }],
    tables: [
      { title: '리프트권', columns: ['월~금', '토·일'], rows: [
        ['2시간권', 67000, 84000], ['3시간권', 71000, 89000], ['4시간권', 77000, 94000], ['6시간권', 81000, 99000],
      ] },
      { title: '장비 세트 대여', columns: sameRate, rows: [
        ['2시간', 27000], ['3시간', 29000], ['4시간', 32000], ['6시간', 35000],
      ] },
      { title: '의류·보호장비 대여', columns: ['의류 세트', '의류 부분', '보호대·고글·헬멧'], rows: [
        ['2시간', 20000, 15000, 5000], ['4시간', 25000, 20000, 7000], ['6시간', 30000, 25000, 10000],
      ] },
    ],
    note: '대인과 소인의 요금은 동일해요. 보호장비는 품목별 적용 조건을 원문에서 확인해 주세요.',
  },
  'high1.com': {
    sources: [{ label: '스키·보드 이용요금', url: 'https://www.high1.com/ski/contents.do?key=750' }],
    tables: [
      { title: '리프트권', columns: sameRate, rows: [['3시간권', 66000], ['4시간권', 73000], ['7시간권', 88000], ['종일권', 111000]] },
      { title: '스키·보드 세트 대여', columns: sameRate, rows: [['4시간', 28000], ['7시간', 38000], ['종일권', 54000]] },
      { title: '부분품 대여', columns: ['4시간', '7시간', '종일권'], rows: [
        ['스키 플레이트·보드 데크', 18000, 20000, 30000], ['스키·보드 부츠', 14000, 16000, 24000],
        ['스키 폴', 4000, 5000, 7000],
      ] },
    ],
  },
  'phoenixhnr.co.kr': {
    sources: [{ label: '스노우파크 리프트·장비 요금', url: 'https://www.phoenixhnr.co.kr/static/pyeongchang/guide/price/snowpark' }],
    tables: [
      { title: '리프트권', columns: sameRate, rows: [
        ['라이트 패스 · 4시간', 89000], ['스마트 패스 · 6시간', 99000],
        ['라이트 패스 · 야간 운영 시', 79000], ['스마트 패스 · 심야 운영 시', 89000],
      ] },
      { title: '장비 대여', columns: sameRate, rows: [
        ['라이트 패스 · 4시간', 38000], ['스마트 패스 · 6시간', 45000], ['1일권', 50000], ['2일권', 60000], ['3일권', 70000],
        ['일반 헬멧', 10000], ['소인 헬멧', 3000], ['고급 헬멧', 15000],
      ] },
    ],
  },
};
