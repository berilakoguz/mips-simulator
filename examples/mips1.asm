#float writing code= 2
#integer writing code= 1
#String writing code=4

#float reading code= 6
#integer reading code= 5
#String reading code=8

.data 
input: .asciiz "bir sıcaklık değeri giriniz: "
sonuc: .asciiz " = "

.text 
.globl main

main:
    li $v0, 4
    la $a0, input 
    syscall 

    li $v0, 5
    syscall

    move $t5, $v0 

    # integer -> float
    mtc1 $t5, $f4
    cvt.s.w $f12, $f4

    jal funksiyon 

    mov.s $f8, $f0

    li $v0, 4
    la $a0, sonuc
    syscall 

    li $v0, 2
    mov.s $f12, $f8
    syscall

    li $v0, 10
    syscall 


funksiyon:
    # 5'i float yap
    li $t0, 5
    mtc1 $t0, $f6
    cvt.s.w $f6, $f6

    # 273'ü float yap
    li $t1, 273
    mtc1 $t1, $f2
    cvt.s.w $f2, $f2

    # f0 = (f12 + 273) / 5
    add.s $f4, $f12, $f2
    div.s $f0, $f4, $f6

    jr $ra
