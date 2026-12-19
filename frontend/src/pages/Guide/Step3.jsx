import { useEffect, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import useGuideStep from './useGuideStep'
import GuideSpeciesTitle from './GuideSpeciesTitle'

import {
  getSensorStatus,
  startEnvironmentCheck,
} from '../../api/guide'

import background from '../../assets/guide/가이드 배경.svg'
import stepTitle from '../../assets/guide/3단계 준비.svg'
import step3intro from '../../assets/guide/3단계 인트로.svg'
import back from '../../assets/guide/뒤로가기.svg'
import sensorButton from '../../assets/guide/센서측정확인하기.svg'

import './Step3.scss'
import { useSound } from '../../sound/SoundProvider'

const Step3 = () => {
  const navigate = useNavigate()
  const location = useLocation()
  const { playSfx } = useSound()

  const entryStep = Number(location.state?.entryStep) || 3

  const {
    checked,
    handleCheck,
    finish,
    busy,
  } = useGuideStep(3, 4, { localChecklist: true })

  const [sensor, setSensor] = useState(null)
  const isSensorConnected = sensor?.status === 'CONNECTED'

  const handleBack = () => {
    if (entryStep === 3) {
      navigate('/guide')
    } else {
      navigate('/guide/step2', {
        state: { entryStep },
      })
    }
  }

  const handleNext = () => {
    playSfx('button')

    if (!isSensorConnected) {
      window.alert('센서 연결을 확인해주세요.')
      return
    }

    finish(async () => {
      await startEnvironmentCheck()

      navigate('/guide/step4', {
        state: { entryStep },
      })
    })
  }

  useEffect(() => {
    const controller = new AbortController()
    let pending = false

    const refresh = async () => {
      if (pending || controller.signal.aborted) return
      pending = true
      try {
        const result = await getSensorStatus(controller.signal)
        if (!controller.signal.aborted) setSensor(result)
      } catch (error) {
        if (controller.signal.aborted) return
        setSensor({
          status: error.code === 'SENSOR_NOT_FOUND' ? 'EMPTY' : 'ERROR',
        })
      } finally {
        pending = false
      }
    }

    refresh()

    const timer = setInterval(refresh, 30000)

    return () => {
      controller.abort()
      clearInterval(timer)
    }
  }, [])

  return (
    <div className="step3">
      <img
        className="step3-background"
        src={background}
        alt=""
      />

      <div className="step3-scroll">
        <div className="step3-inner">
          <button
            className="step3-back"
            onClick={handleBack}
          >
            <img src={back} alt="뒤로가기" />
          </button>

          <div className="step3-progress">
            <div className="progress-dot active"></div>
            <div className="progress-line"></div>
            <div className="progress-dot active"></div>
            <div className="progress-line"></div>
            <div className="progress-dot active"></div>
            <div className="progress-line"></div>
            <div className="progress-dot"></div>
            <div className="progress-line"></div>
            <div className="progress-dot"></div>
          </div>

          <img
            className="step3-title"
            src={stepTitle}
            alt="3단계 센서 설치"
          />

          <GuideSpeciesTitle
            className="step3-intro"
            image={step3intro}
            text="의 사육장에 센서를 설치해봐요!"
          />

          <div className="step3-card card1">
            <div className="card-title">
              <span data-text="01">01</span>
              <strong>센서 연결하기</strong>
            </div>

            <p>
              미등록 센서는 마이에서 연결해주세요. 30초마다 상태를 확인해요.
            </p>

            <div
              className={`sensor-connect ${
                isSensorConnected ? 'connected' : ''
              }`}
            >
              {isSensorConnected ? (
                <>
                  <div className="sensor-name">
                    <span className="sensor-status"></span>

                    <strong>Geckozy Sensor</strong>
                  </div>

                  <div className="sensor-info">
                    <span>연결됨</span>
                  </div>
                </>
              ) : sensor?.status === 'EMPTY' ? (
                <button type="button" onClick={() => navigate('/my/sensor')}>
                  마이에서 센서 등록하기
                </button>
              ) : sensor?.status === 'DISCONNECTED' ? (
                <span>연결 끊김 · 센서 전원과 통신 상태를 확인해주세요.</span>
              ) : (
                <span>{sensor ? '센서 조회 실패 · 잠시 후 다시 시도해요.' : '센서 확인 중…'}</span>
              )}
            </div>
          </div>

          <div className="step3-card card2">
            <div className="card-title">
              <span data-text="02">02</span>
              <strong>센서 설치하기</strong>
            </div>

            <p>
              도마뱀의 생활 공간에 적절한 환경을 확인할 수 있는 위치에 설치해주세요.
            </p>

            <p>
              센서 위치에 따라 측정값이 달라질 수 있으므로,
              열원이나 보금자리가 직접 닿는 곳은 피해주세요.
            </p>

            <div className="sensor-check-box">
              <div className="sensor-check-title">
                <span className="sensor-check-bar"></span>
                <strong>설치할 때 확인해주세요</strong>
              </div>

              <div className="sensor-check-list">
                <label>
                  <input
                    type="checkbox"
                    checked={checked[0]}
                    disabled={busy}
                    onChange={() => handleCheck(0)}
                  />{' '}
                  센서가 열원 바로 아래에 있지 않아요
                </label>

                <label>
                  <input
                    type="checkbox"
                    checked={checked[1]}
                    disabled={busy}
                    onChange={() => handleCheck(1)}
                  />{' '}
                  몸무게 등이 센서에 직접 닿지 않아요
                </label>

                <label>
                  <input
                    type="checkbox"
                    checked={checked[2]}
                    disabled={busy}
                    onChange={() => handleCheck(2)}
                  />{' '}
                  물그릇 바로 옆처럼 습도가 과도적으로 높은 곳을 피했어요
                </label>

                <label>
                  <input
                    type="checkbox"
                    checked={checked[3]}
                    disabled={busy}
                    onChange={() => handleCheck(3)}
                  />{' '}
                  도마뱀의 센서를 떨어뜨리거나 손상시키지 않도록 주의했어요
                </label>
              </div>
            </div>
          </div>

          <button
            className="step3-button"
            onClick={handleNext}
          >
            <img
              src={sensorButton}
              alt="센서 측정 확인하기"
            />
          </button>
        </div>
      </div>
    </div>
  )
}

export default Step3