import type { Metadata } from 'next';
import Link from 'next/link';

export const metadata: Metadata = {
  title: '개인정보처리방침 | OUTPICK',
  description: 'OUTPICK 개인정보처리방침',
  robots: { index: false, follow: false },
};

const privacyOperator = process.env.NEXT_PUBLIC_PRIVACY_OPERATOR ?? 'OUTPICK 팀';
const privacyEmail = process.env.NEXT_PUBLIC_PRIVACY_EMAIL;
const privacyEffectiveDate = process.env.NEXT_PUBLIC_PRIVACY_EFFECTIVE_DATE;

const sections = [
  { id: 'purpose', number: '01', title: '처리 목적과 항목' },
  { id: 'retention', number: '02', title: '보유 및 이용 기간' },
  { id: 'sharing', number: '03', title: '제3자 제공과 처리 위탁' },
  { id: 'deletion', number: '04', title: '개인정보 파기' },
  { id: 'rights', number: '05', title: '이용자의 권리' },
  { id: 'security', number: '06', title: '보호 조치' },
  { id: 'contact', number: '07', title: '문의처' },
  { id: 'changes', number: '08', title: '방침 변경' },
];

const sectionClass = 'scroll-mt-28 border-b border-[#e5e9ef] py-9 last:border-b-0 md:py-11';
const titleClass = 'mb-5 flex items-baseline gap-3 text-[20px] font-extrabold tracking-[-.04em] text-[#1b2841] md:text-[22px]';
const bodyClass = 'text-[14px]/[1.85] text-[#4b596d] md:text-[15px]/[1.85]';

export default function PrivacyPage() {
  return (
    <main className="min-h-[calc(100vh-var(--service-header-height))] bg-[#f6f8fb] px-5 pb-24 pt-11 md:px-10 md:pt-16">
      <div className="mx-auto max-w-[1110px]">
        <nav aria-label="현재 위치" className="mb-8 flex items-center gap-2 text-xs font-semibold text-[#8290a3]">
          <Link href="/" className="hover:text-[#5147ff]">홈</Link><span aria-hidden="true">/</span><span className="text-[#42516a]">개인정보처리방침</span>
        </nav>
        <div className="mb-9 border-b border-[#dfe5ee] pb-9 md:mb-12 md:pb-11">
          <h1 className="text-[34px]/[1.15] font-black tracking-[-.06em] text-[#17243c] md:text-[49px]">개인정보처리방침</h1>
          <p className="mt-5 max-w-[720px] text-[15px]/[1.75] text-[#5e6a7d]">OUTPICK에서 어떤 정보를 왜 처리하고, 이용자가 자신의 정보를 어떻게 관리할 수 있는지 안내합니다.</p>
        </div>

        <div className="grid gap-8 lg:grid-cols-[245px_minmax(0,1fr)] lg:gap-12">
          <aside className="self-start lg:sticky lg:top-8">
            <div className="rounded-[22px] border border-[#e3e8ef] bg-white p-5 shadow-[0_12px_32px_-28px_#24355566]">
              <p className="mb-4 text-[11px] font-extrabold tracking-[.14em] text-[#8a96a9]">목차</p>
              <ol className="grid grid-cols-2 gap-1 lg:grid-cols-1">
                {sections.map(section => <li key={section.id}><a className="flex items-center gap-2.5 rounded-lg px-2 py-2 text-[12px] font-semibold text-[#526176] transition-colors hover:bg-[#f1f0ff] hover:text-[#5147ff]" href={`#${section.id}`}><span className="text-[10px] font-bold text-[#a5aabd]">{section.number}</span>{section.title}</a></li>)}
              </ol>
            </div>
          </aside>

          <article className="rounded-[24px] border border-[#e3e8ef] bg-white px-5 shadow-[0_16px_46px_-35px_#24355566] md:px-10">
            <section id="purpose" className={sectionClass}>
              <h2 className={titleClass}><span className="text-sm font-bold text-[#6d63e6]">01</span>처리 목적과 항목</h2>
              <div className={`${bodyClass} space-y-4`}>
                <p>OUTPICK은 회원가입과 계정 관리에 이메일, 닉네임, 비밀번호를 사용합니다. 비밀번호는 원문 대신 해시값으로 저장합니다.</p>
                <p>간편 로그인 시 서비스 계정과 연결하기 위해 로그인 제공자와 제공자별 회원 식별자를 저장합니다. 제공자가 전달한 표시 이름 또는 닉네임을 사용자 이름으로 사용합니다. 닉네임이 전달되지 않으면 OUTPICK에서 기본 닉네임을 부여합니다.</p>
                <p>회원이 이용하는 관심 장소, 알림 설정, 후기와 사진은 해당 기능을 제공하고 관리하기 위해 처리합니다. 후기 신고가 접수되면 신고 사유와 처리 상태를 관리합니다.</p>
                <p>로그인 상태 유지, 비밀번호 재설정, 반복 로그인 시도 제한에 필요한 인증 정보와 접속 관련 정보도 처리합니다. 위치 권한을 허용하고 거리순 정렬을 선택하면 브라우저가 제공한 위도·경도를 장소 조회 요청에 사용합니다.</p>
                <p>접속 통계는 30일간 유효한 임의의 브라우저 쿠키로 집계합니다. 장소별 중복 확인에는 한국 시간 날짜별로 생성한 식별값을 사용하며, 지난 날짜의 식별값은 주기적으로 삭제합니다. 조회수에는 회원 ID를 저장하지 않습니다.</p>
              </div>
            </section>
            <section id="retention" className={sectionClass}>
              <h2 className={titleClass}><span className="text-sm font-bold text-[#6d63e6]">02</span>보유 및 이용 기간</h2>
              <p className={bodyClass}>계정 정보와 관심 장소, 후기, 알림 설정은 계정 유지와 기능 제공에 사용합니다. 비밀번호 재설정에 쓰는 인증 정보는 발급된 인증 수단의 유효기간까지만 사용할 수 있습니다. 회원 탈퇴 시 서비스 데이터의 파기 절차는 제4항을 따릅니다.</p>
            </section>
            <section id="sharing" className={sectionClass}>
              <h2 className={titleClass}><span className="text-sm font-bold text-[#6d63e6]">03</span>제3자 제공과 처리 위탁</h2>
              <p className={bodyClass}>장소 지도는 카카오맵을 통해 표시합니다. 길찾기를 선택하면 해당 장소의 이름과 좌표가 포함된 카카오맵 페이지로 이동합니다. 비밀번호 재설정을 요청한 경우 재설정 링크를 계정 이메일 주소로 발송합니다.</p>
            </section>
            <section id="deletion" className={sectionClass}>
              <h2 className={titleClass}><span className="text-sm font-bold text-[#6d63e6]">04</span>개인정보 파기</h2>
              <p className={bodyClass}>회원이 탈퇴를 요청하면 가입 방식에 따라 비밀번호 또는 소셜 계정으로 본인 여부를 확인합니다. 소셜 회원이 탈퇴하면 서비스의 계정 연결 정보를 삭제하고 해당 제공자에게 연결 해제를 요청합니다. 탈퇴 처리 시 계정에 연결된 관심 장소, 후기와 후기 사진, 개인 알림 및 인증 정보를 서비스에서 삭제하거나 접근할 수 없게 처리하며 기존 로그인 세션을 무효화합니다.</p>
            </section>
            <section id="rights" className={sectionClass}>
              <h2 className={titleClass}><span className="text-sm font-bold text-[#6d63e6]">05</span>이용자의 권리</h2>
              <p className={bodyClass}>이용자는 자신의 개인정보에 대한 열람, 정정·삭제, 처리정지 등을 요청할 수 있습니다. 마이페이지에서 관심 장소와 알림 설정을 변경하고 회원 탈퇴를 요청할 수 있습니다. 권리 행사 요청을 처리하는 데 필요한 범위에서 본인 여부를 확인합니다.</p>
            </section>
            <section id="security" className={sectionClass}>
              <h2 className={titleClass}><span className="text-sm font-bold text-[#6d63e6]">06</span>보호 조치</h2>
              <p className={bodyClass}>비밀번호는 해시값으로 저장하고, 회원 전용 기능에는 인증과 접근 권한 확인을 적용합니다. 인증 쿠키는 브라우저 스크립트가 읽지 못하도록 설정합니다. 비밀번호 재설정 토큰은 원문 대신 해시값을 저장합니다.</p>
            </section>
            <section id="contact" className={sectionClass}>
              <h2 className={titleClass}><span className="text-sm font-bold text-[#6d63e6]">07</span>개인정보 문의처</h2>
              <div className={bodyClass}>
                {privacyOperator && <p>운영 주체 · {privacyOperator}</p>}
                {privacyEmail && <p>개인정보 열람·정정·삭제·처리정지 요청 · <a className="underline" href={`mailto:${privacyEmail}`}>{privacyEmail}</a></p>}
                <p>개인정보 침해 신고나 상담은 <a className="underline" href="https://privacy.kisa.or.kr/">개인정보침해 신고센터</a>를 이용할 수 있습니다.</p>
              </div>
            </section>
            <section id="changes" className={sectionClass}>
              <h2 className={titleClass}><span className="text-sm font-bold text-[#6d63e6]">08</span>방침 변경</h2>
              <p className={bodyClass}>처리 내용이 변경되면 변경된 내용과 적용일을 이 페이지에 공개합니다.</p>
              {privacyEffectiveDate && <p className={bodyClass}>시행일 · <time dateTime={privacyEffectiveDate}>{privacyEffectiveDate}</time></p>}
            </section>
          </article>
        </div>
        <div className="mt-10 flex justify-between border-t border-[#dfe5ee] pt-5 text-xs text-[#8491a3]"><span>OUTPICK · 밖으로, 더 멀리</span><Link href="/" className="font-bold text-[#5147ff] hover:underline">장소 탐색으로 돌아가기 ↗</Link></div>
      </div>
    </main>
  );
}
